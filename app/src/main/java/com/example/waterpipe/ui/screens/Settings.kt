package com.example.waterpipe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.domain.Progress
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.IconView
import com.example.waterpipe.ui.components.BigSwitch
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C

@Composable
fun SettingsScreen(
    progress: Progress,
    onBack: () -> Unit,
    onMusic: (Boolean) -> Unit,
    onSfx: (Boolean) -> Unit,
    onVoice: (Boolean) -> Unit,
    onReplayTutorial: () -> Unit,
    onReset: () -> Unit,
) {
    DesignBox {
        RoundIconButton(IconKind.Back, stringResource(R.string.back), onBack, Modifier.at(48, 40, 96, 104))
        Text(stringResource(R.string.settings), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.at(520, 44, 300, 90))
        Box(
            Modifier.at(240, 160, 800, 600)
                .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(36.dp))
                .border(5.dp, C.WoodBorder, RoundedCornerShape(36.dp)),
        ) {
            SettingRow(24, IconKind.SoundOn, stringResource(R.string.music), progress.music, onMusic)
            SettingRow(124, IconKind.Star, stringResource(R.string.sfx), progress.sfx, onSfx)
            SettingRow(224, IconKind.Speaker, stringResource(R.string.voice), progress.voice, onVoice)
            ChunkyButton(stringResource(R.string.replay_tutorial), onReplayTutorial, 560f, 96f, Tone.Secondary, Modifier.at(120, 340, 560, 104), fontSize = 36)
            Row(Modifier.at(40, 470, 720, 40), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(4.dp).background(C.CellBorder))
                Text(stringResource(R.string.for_adults), color = C.TextBrown, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                Box(Modifier.weight(1f).height(4.dp).background(C.CellBorder))
            }
            ChunkyButton(stringResource(R.string.reset_progress), onReset, 560f, 96f, Tone.Locked, Modifier.at(120, 500, 560, 104), fontSize = 36)
        }
    }
}

@Composable
private fun SettingRow(y: Int, icon: IconKind, label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.at(40, y, 720, 96), verticalAlignment = Alignment.CenterVertically) {
        IconView(icon, 56.dp, C.Ink)
        Spacer(Modifier.width(20.dp))
        Text(label, color = C.TextBrown, fontSize = 38.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        BigSwitch(on, stringResource(R.string.on), stringResource(R.string.off), onChange, label)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun SettingsPreview() = SettingsScreen(Progress(), {}, {}, {}, {}, {}, {})
