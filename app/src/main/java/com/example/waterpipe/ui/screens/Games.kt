package com.example.waterpipe.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.drawFlower
import com.example.waterpipe.ui.art.drawHeart
import com.example.waterpipe.ui.art.drawBuilding
import com.example.waterpipe.ui.art.drawMonster
import com.example.waterpipe.ui.art.drawStub
import com.example.waterpipe.ui.art.drawTap
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C

/** Game selection: pipe game or tracing game. */
@Composable
fun GamesScreen(pipeStars: Int, traceStars: Int, onBack: () -> Unit, onPipe: () -> Unit, onTrace: () -> Unit) {
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.games_title), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(480, 44, 320, 90))
        GameCard(160, stringResource(R.string.game_pipe), pipeStars, Tone.Primary, onPipe) {
            Canvas(Modifier.at(0, 0, 420, 240)) {
                drawTap(Offset(10f, 90f), 100f)
                drawStub(Offset(100f, 140f), Offset(300f, 140f), 24f, true)
                drawFlower(Offset(350f, 130f), 50f, 1f)
            }
        }
        GameCard(700, stringResource(R.string.game_trace), traceStars, Tone.Success, onTrace) {
            Canvas(Modifier.at(0, 0, 420, 240)) {
                drawLine(C.TextBrown, Offset(80f, 170f), Offset(340f, 170f), strokeWidth = 8f, cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 20f)))
                drawMonster(Offset(90f, 215f), 120f)
                drawBuilding(Offset(340f, 215f), 90f, 170f, 0f, 0f)
            }
        }
    }
}

@Composable
private fun GameCard(x: Int, label: String, stars: Int, tone: Tone, onClick: () -> Unit, art: @Composable () -> Unit) {
    Box(
        Modifier.at(x, 170, 420, 520)
            .background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(36.dp))
            .border(5.dp, C.WoodBorder, RoundedCornerShape(36.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.at(0, 20, 420, 240)) { art() }
        StarChip(stars, stringResource(R.string.stars_total_desc, stars), Modifier.at(116, 270, 188, 88))
        ChunkyButton(label, onClick, 360f, 112f, tone, Modifier.at(30, 380, 360, 120), fontSize = 38)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GamesPreview() = GamesScreen(3, 1, {}, {}, {})
