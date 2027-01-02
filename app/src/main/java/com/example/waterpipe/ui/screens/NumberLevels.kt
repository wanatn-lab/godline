package com.example.waterpipe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.domain.tracing.NumberProgress
import com.example.waterpipe.domain.tracing.Numbers
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.RoundIconButton
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.theme.C

@Composable
fun NumberLevelsScreen(progress: NumberProgress, voiceAvailable: Boolean, onVoiceSettings: () -> Unit, onBack: () -> Unit, onPlay: (Int) -> Unit) {
    DesignBox {
        RoundIconButton(IconKind.Back, "กลับ", onBack, Modifier.at(48, 40, 96, 104))
        Text("ฝึกเขียนเลข 1–20", color = C.TextBrown, fontSize = 50.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.at(170, 45, 620, 80))
        Text("เลือกเลขที่อยากเขียน", color = C.Ink, fontSize = 28.sp, modifier = Modifier.at(180, 120, 500, 44))
        Text("ทำแล้ว ${progress.completed.size} / 20", color = C.Ink, fontSize = 26.sp, modifier = Modifier.at(890, 58, 320, 45))
        if (!voiceAvailable) {
            Text("เครื่องนี้ยังไม่พร้อมอ่านเสียงไทย", color = C.TextBrown, fontSize = 22.sp, modifier = Modifier.at(690, 110, 350, 42))
            ChunkyButton("ตั้งค่าเสียง", onVoiceSettings, 160f, 50f, Tone.Secondary, Modifier.at(1050, 100, 160, 58), fontSize = 20)
        }
        for (n in 1..Numbers.COUNT) {
            val done = n in progress.completed
            val col = (n - 1) % 5
            val row = (n - 1) / 5
            Box(
                Modifier.at(175 + col * 190, 185 + row * 140, 140, 110)
                    .background(if (done) C.Success else C.Primary, RoundedCornerShape(26.dp))
                    .border(5.dp, if (done) C.SuccessBorder else C.PrimaryBorder, RoundedCornerShape(26.dp))
                    .semantics { contentDescription = "เลข $n" + if (done) " เขียนแล้ว" else "" }
                    .clickable(role = Role.Button) { onPlay(n) },
                contentAlignment = Alignment.Center,
            ) { Text(n.toString(), color = C.ButtonText, fontSize = 50.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun NumberCompleteScreen(number: Int, onReplay: () -> Unit, onNext: () -> Unit, onLevels: () -> Unit) {
    DesignBox {
        Text("เขียนเลข $number เสร็จแล้ว", color = C.TextBrown, fontSize = 55.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.at(190, 180, 900, 90))
        Text(if (number == Numbers.COUNT) "ครบ 20 แล้ว พักสายตากันนะ" else "จะลองอีกครั้งหรือเลือกเลขถัดไปก็ได้",
            color = C.Ink, fontSize = 32.sp, textAlign = TextAlign.Center, modifier = Modifier.at(180, 290, 920, 70))
        ChunkyButton("เขียนอีกครั้ง", onReplay, 270f, 100f, Tone.Secondary, Modifier.at(190, 440, 270, 108), fontSize = 32)
        if (number < Numbers.COUNT) {
            ChunkyButton("เลขถัดไป", onNext, 270f, 100f, Tone.Primary, Modifier.at(505, 440, 270, 108), fontSize = 34)
        }
        ChunkyButton("เลือกเลข", onLevels, 270f, 100f, Tone.Secondary, Modifier.at(820, 440, 270, 108), fontSize = 32)
    }
}
