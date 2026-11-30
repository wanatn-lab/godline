package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.Piece
import com.example.waterpipe.domain.PieceType
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.drawFlower
import com.example.waterpipe.ui.art.drawPipe
import com.example.waterpipe.ui.art.drawStub
import com.example.waterpipe.ui.art.drawTap
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

@Composable
fun HowToScreen(voiceOn: Boolean, onSpeak: (String) -> Unit, onBack: () -> Unit, onDone: () -> Unit) {
    val t by rememberPulse(1300)
    val texts = listOf(stringResource(R.string.how_1), stringResource(R.string.how_2), stringResource(R.string.how_3))
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.how_to_play), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(480, 44, 320, 90))
        for (i in 0 until 3) {
            val x = 48 + i * 400
            Box(
                Modifier.at(x, 160, 368, 440)
                    .background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(32.dp))
                    .border(5.dp, C.WoodBorder, RoundedCornerShape(32.dp)),
            ) {
                Box(Modifier.at(20, 16, 56, 56).background(C.Primary, RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = C.ButtonText, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
                Canvas(Modifier.at(24, 80, 320, 200)) {
                    val d = density
                    when (i) {
                        0 -> { // a pipe slides into the empty cell
                            drawRoundRect(C.Cell, Offset(190f * d, 40f * d), androidx.compose.ui.geometry.Size(110f * d, 110f * d), androidx.compose.ui.geometry.CornerRadius(14f * d))
                            val px = 20f + 170f * t
                            drawPipe(Piece(PieceType.STRAIGHT, 0), Offset(px * d, 40f * d), 110f * d, false)
                        }
                        1 -> { // the pipe turns
                            drawRoundRect(C.Cell, Offset(105f * d, 40f * d), androidx.compose.ui.geometry.Size(110f * d, 110f * d), androidx.compose.ui.geometry.CornerRadius(14f * d))
                            drawPipe(Piece(PieceType.CURVE, if (t > 0.5f) 1 else 0), Offset(105f * d, 40f * d), 110f * d, false)
                        }
                        else -> { // water reaches the flower
                            drawTap(Offset(0f, 50f * d), 90f * d)
                            drawStub(Offset(80f * d, 100f * d), Offset(230f * d, 100f * d), 22f * d, true)
                            drawFlower(Offset(260f * d, 100f * d), 46f * d, t)
                        }
                    }
                }
                Text(texts[i], color = C.TextBrown, fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(20, 290, 328, 80))
                RoundIconButton(
                    if (voiceOn) IconKind.Speaker else IconKind.SpeakerOff, stringResource(R.string.speak),
                    { onSpeak(texts[i]) }, Modifier.at(136, 372, 96, 104), enabled = voiceOn,
                )
            }
        }
        ChunkyButton(stringResource(R.string.understood), onDone, 400f, 96f, Tone.Primary, Modifier.at(440, 656, 400, 104), fontSize = 44)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun HowToPreview() = HowToScreen(true, {}, {}, {})
