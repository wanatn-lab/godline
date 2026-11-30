package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.drawEndMarker
import com.example.waterpipe.ui.art.drawMonster
import com.example.waterpipe.ui.art.drawBuilding
import com.example.waterpipe.ui.art.drawPerson
import com.example.waterpipe.ui.art.drawStartMarker
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberPulse
import com.example.waterpipe.ui.theme.C

/** Three short visual steps: start, trace the dotted line, reach mother. */
@Composable
fun TraceHowToScreen(onBack: () -> Unit, onDone: () -> Unit) {
    val t by rememberPulse(1500)
    val texts = listOf(stringResource(R.string.trace_how_1), stringResource(R.string.trace_how_2), stringResource(R.string.trace_how_3))
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.how_to_play), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(480, 44, 320, 90))
        for (i in 0 until 3) {
            Box(
                Modifier.at(48 + i * 400, 160, 368, 440)
                    .background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(32.dp))
                    .border(5.dp, C.WoodBorder, RoundedCornerShape(32.dp)),
            ) {
                Box(Modifier.at(20, 16, 56, 56).background(C.Primary, RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = C.ButtonText, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
                Canvas(Modifier.at(24, 80, 320, 240)) {
                    scale(density, Offset.Zero) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(2f, 20f))
                        when (i) {
                            0 -> {
                                drawStartMarker(Offset(70f, 200f), 28f + 4f * t)
                                drawMonster(Offset(70f, 190f), 130f)
                            }
                            1 -> {
                                drawLine(C.TextBrown, Offset(40f, 190f), Offset(280f, 190f), strokeWidth = 8f, cap = StrokeCap.Round, pathEffect = dash)
                                drawLine(C.Water, Offset(40f, 190f), Offset(40f + 240f * t, 190f), strokeWidth = 18f, cap = StrokeCap.Round)
                                drawMonster(Offset(40f + 240f * t, 190f), 110f)
                            }
                            else -> {
                                drawEndMarker(Offset(250f, 205f), 26f)
                                scale(0.48f, Offset.Zero) { drawBuilding(Offset(540f, 330f), 140f, 190f, 0f, 0f) }
                            }
                        }
                    }
                }
                Text(texts[i], color = C.TextBrown, fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(20, 340, 328, 80))
            }
        }
        ChunkyButton(stringResource(R.string.understood), onDone, 400f, 96f, Tone.Primary, Modifier.at(440, 656, 400, 104), fontSize = 44)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun TraceHowToPreview() = TraceHowToScreen({}, {})
