package com.example.waterpipe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.domain.tracing.WordBank
import com.example.waterpipe.domain.tracing.WordProgress
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.StarChip
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C

/** Word list: themes down the left, the words of the chosen theme as a grid (5 per row). Every word can be opened at any time. */
@Composable
fun WordLevelsScreen(
    progress: WordProgress,
    difficulty: TraceDifficulty,
    onBack: () -> Unit,
    onPlay: (Int) -> Unit,
    onDifficulty: (TraceDifficulty) -> Unit = {},
    onRound: (Int?) -> Unit = {},
) {
    var theme by remember { mutableIntStateOf(0) }
    val words = WordBank.inTheme(theme)
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.word_title), color = C.TextBrown, fontSize = 48.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(180, 52, 640, 90), maxLines = 1)
        StarChip(progress.stars, stringResource(R.string.word_stars_total_desc, progress.stars, WordBank.count), Modifier.at(1044, 40, 188, 88), total = WordBank.count)
        val labels = listOf(R.string.diff_easy, R.string.diff_medium, R.string.diff_steady)
        TraceDifficulty.values().forEachIndexed { i, d ->
            val on = difficulty == d
            val label = stringResource(labels[i])
            Box(
                Modifier.at(740 + i * 100, 100, 92, 40)
                    .semantics { contentDescription = label }
                    .background(if (on) C.Primary else Color.White.copy(alpha = 0.7f), CircleShape)
                    .border(3.dp, if (on) C.PrimaryBorder else C.TextBrown.copy(alpha = 0.3f), CircleShape)
                    .clickable(role = Role.Button) { onDifficulty(d) },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = C.TextBrown, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
        // themes
        WordBank.themes.forEachIndexed { i, t ->
            val on = theme == i
            val done = WordBank.inTheme(i).count { it.id in progress.completed }
            Box(
                Modifier.at(48, 160 + i * 78, 300, 68)
                    .semantics { contentDescription = t.name }
                    .background(if (on) C.Primary else Color.White.copy(alpha = 0.7f), RoundedCornerShape(34.dp))
                    .border(4.dp, if (on) C.PrimaryBorder else C.TextBrown.copy(alpha = 0.3f), RoundedCornerShape(34.dp))
                    .clickable(role = Role.Button) { theme = i },
                contentAlignment = Alignment.Center,
            ) { Text("${t.name}  $done/${t.words.size}", color = C.TextBrown, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
        ChunkyButton(stringResource(R.string.round_random_theme), { onRound(theme) }, 390f, 84f, Tone.Primary, Modifier.at(384, 690, 390, 90), fontSize = 28)
        ChunkyButton(stringResource(R.string.round_random_all), { onRound(null) }, 390f, 84f, Tone.Secondary, Modifier.at(800, 690, 390, 90), fontSize = 28)
        // words of the theme
        words.forEachIndexed { k, w ->
            val col = k % 5
            val row = k / 5
            val done = w.id in progress.completed
            val desc = stringResource(if (done) R.string.word_level_done else R.string.word_level_open, w.text)
            Box(
                Modifier.at(384 + col * 170, 160 + row * 100, 160, 94)
                    .semantics { contentDescription = desc }
                    .background(if (done) C.Success else C.Primary, RoundedCornerShape(26.dp))
                    .border(5.dp, if (done) C.SuccessBorder else C.PrimaryBorder, RoundedCornerShape(26.dp))
                    .clickable(role = Role.Button) { onPlay(w.id) },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(w.text, color = C.ButtonText, fontSize = if (w.text.length > 8) 24.sp else 30.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                    Text(w.thai, color = C.ButtonText, fontSize = 18.sp, maxLines = 1, textAlign = TextAlign.Center)
                }
                if (done) Text("★", color = Color.White, fontSize = 26.sp, modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp))
            }
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun WordLevelsPreview() = WordLevelsScreen(WordProgress(setOf(1, 3)), TraceDifficulty.Easy, {}, {})
