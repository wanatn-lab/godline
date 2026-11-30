package com.example.waterpipe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.AdultQuestion
import com.example.waterpipe.domain.newAdultQuestion
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C

/** Two-step adult gate: a sum question, then a confirmation. A wrong answer silently shows a new question. */
@Composable
fun AdultGateScreen(onCancel: () -> Unit, onConfirmed: () -> Unit) {
    var question by remember { mutableStateOf<AdultQuestion>(newAdultQuestion()) }
    var confirming by remember { mutableStateOf(false) }
    DesignBox {
        Box(Modifier.at(0, 0, 1280, 800).background(C.Dim).clickable(enabled = false) {})
        Box(
            Modifier.at(250, 130, 780, 540)
                .background(Color.White, RoundedCornerShape(36.dp))
                .border(6.dp, C.WoodBorder, RoundedCornerShape(36.dp)),
        ) {
            if (!confirming) {
                Text(stringResource(R.string.adult_only), color = C.TextBrown, fontSize = 46.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(40, 28, 700, 70))
                Text(stringResource(R.string.adult_question), color = C.Ink, fontSize = 30.sp, textAlign = TextAlign.Center, modifier = Modifier.at(40, 104, 700, 50))
                Text(stringResource(R.string.adult_equation, question.a, question.b), color = C.TextBrown, fontSize = 72.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(40, 164, 700, 100))
                question.options.forEachIndexed { i, value ->
                    ChunkyButton("$value", {
                        if (question.isCorrect(value)) confirming = true else question = newAdultQuestion()
                    }, 200f, 96f, Tone.Secondary, Modifier.at(50 + i * 240, 292, 200, 104), fontSize = 46)
                }
                ChunkyButton(stringResource(R.string.cancel), onCancel, 300f, 88f, Tone.Locked, Modifier.at(240, 420, 300, 96), fontSize = 36)
            } else {
                Text(stringResource(R.string.clear_all_title), color = C.TextBrown, fontSize = 50.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(40, 100, 700, 90))
                ChunkyButton(stringResource(R.string.confirm), onConfirmed, 320f, 96f, Tone.Primary, Modifier.at(50, 320, 320, 104), fontSize = 40)
                ChunkyButton(stringResource(R.string.cancel), onCancel, 320f, 96f, Tone.Locked, Modifier.at(410, 320, 320, 104), fontSize = 40)
            }
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun AdultGatePreview() = AdultGateScreen({}, {})
