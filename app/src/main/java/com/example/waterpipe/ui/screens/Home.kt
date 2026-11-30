package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.drawBee
import com.example.waterpipe.ui.art.drawDrop
import com.example.waterpipe.ui.art.drawFlower
import com.example.waterpipe.ui.art.drawStub
import com.example.waterpipe.ui.art.drawTap
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

@Composable
fun HomeScreen(stars: Int, continueLevel: Int?, onPlay: () -> Unit, onContinue: () -> Unit, onSettings: () -> Unit) {
    val pulse by rememberPulse(1400)
    DesignBox {
        Canvas(Modifier.at(0, 0, 1280, 800)) {
            val d = density
            // tap, pipe with a dashed gap, thirsty flower
            drawTap(Offset(70f * d, 590f * d), 130f * d)
            drawStub(Offset(190f * d, 662f * d), Offset(420f * d, 662f * d), 26f * d, false)
            drawLine(C.PipeOutline, Offset(420f * d, 662f * d), Offset(470f * d, 662f * d), strokeWidth = 8f * d,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f * d, 12f * d)))
            drawStub(Offset(1010f * d, 662f * d), Offset(1060f * d, 662f * d), 26f * d, false)
            drawFlower(Offset(1130f * d, 650f * d), 70f * d, 0f, sway = pulse - 0.5f)
            drawDrop(Offset(640f * d, 650f * d + pulse * 12f * d), 56f * d)
            drawBee(Offset(860f * d, 560f * d + pulse * 16f * d), 26f * d, pulse)
        }
        Box(
            Modifier.at(290, 56, 700, 200)
                .background(C.Wood, RoundedCornerShape(36.dp))
                .border(5.dp, C.WoodBorder, RoundedCornerShape(36.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.title), color = Color_White, fontSize = 68.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Text(stringResource(R.string.subtitle), color = C.Cell, fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
        ChunkyButton(stringResource(R.string.play), onPlay, 400f, 132f, Tone.Primary, Modifier.at(440, 304, 400, 140), fontSize = 56)
        if (continueLevel != null) {
            ChunkyButton(stringResource(R.string.continue_level, continueLevel), onContinue, 400f, 104f, Tone.Success, Modifier.at(440, 470, 400, 112), fontSize = 38)
        }
        StarChip(stars, stringResource(R.string.stars_total_desc, stars), Modifier.at(48, 40, 188, 88))
        RoundIconButton(IconKind.Gear, stringResource(R.string.settings), onSettings, Modifier.at(1136, 40, 96, 104))
    }
}

private val Color_White = androidx.compose.ui.graphics.Color.White

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun HomePreview() = HomeScreen(3, 4, {}, {}, {})
