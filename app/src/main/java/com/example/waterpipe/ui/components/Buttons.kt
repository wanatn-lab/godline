package com.example.waterpipe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.example.waterpipe.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.ui.art.IconKind
import com.example.waterpipe.ui.art.IconView
import com.example.waterpipe.ui.art.drawStar
import com.example.waterpipe.ui.theme.C

enum class Tone(val fill: Color, val edge: Color, val text: Color) {
    Primary(C.Primary, C.PrimaryBorder, C.ButtonText),
    Success(C.Success, C.SuccessBorder, C.Ink),
    Secondary(C.Secondary, C.SecondaryBorder, C.Ink),
    Locked(C.Locked, C.LockedBorder, C.Ink),
}

/** Chunky 3D button (SPEC §3): 5dp border, 8dp bottom shadow, pressed = down 6dp, shadow 2dp. */
@Composable
fun Chunky(
    w: Float,
    h: Float,
    tone: Tone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape((h * 0.3f).dp),
    enabled: Boolean = true,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val drop = if (pressed) 6f else 0f
    val base = Modifier
        .size(w.dp, (h + 8f).dp)
        .alpha(if (enabled) 1f else 0.5f)
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { if (description != null) contentDescription = description }
    Box(modifier.then(base)) {
        Box(Modifier.offset(y = 8.dp).size(w.dp, h.dp).background(tone.edge, shape))
        Box(
            Modifier
                .offset(y = drop.dp)
                .size(w.dp, h.dp)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(tone.fill, androidx.compose.ui.graphics.Color.White, 0.28f), tone.fill, androidx.compose.ui.graphics.lerp(tone.fill, tone.edge, 0.18f))), shape)
                .border(BorderStroke(5.dp, tone.edge), shape),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    w: Float,
    h: Float,
    tone: Tone = Tone.Primary,
    modifier: Modifier = Modifier,
    fontSize: Int = 40,
    enabled: Boolean = true,
    icon: IconKind? = null,
) {
    Chunky(w, h, tone, onClick, modifier, enabled = enabled) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                IconView(icon, (h * 0.42f).dp, tone.text)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, color = tone.text, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default, textAlign = TextAlign.Center)
        }
    }
}

/** Round icon button; [description] is read by screen readers. */
@Composable
fun RoundIconButton(
    icon: IconKind,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Float = 96f,
    tone: Tone = Tone.Secondary,
    enabled: Boolean = true,
) {
    Chunky(size, size, tone, onClick, modifier, shape = CircleShape, enabled = enabled, description = description) {
        IconView(icon, (size * 0.55f).dp, tone.text)
    }
}

/** Pill showing completed levels with a star. */
@Composable
fun StarChip(count: Int, description: String, modifier: Modifier = Modifier, total: Int = 30) {
    Box(
        modifier
            .size(188.dp, 88.dp)
            .background(Color.White, RoundedCornerShape(44.dp))
            .border(BorderStroke(5.dp, C.PrimaryBorder), RoundedCornerShape(44.dp))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(48.dp)) { drawStar(size.width / 2, size.height / 2, size.width * 0.5f) }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (total != 30) R.string.trace_stars_total else R.string.stars_total, count), color = C.TextBrown, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Setting switch 148x76 with a check/cross icon and the words เปิด/ปิด (never colour alone). */
@Composable
fun BigSwitch(on: Boolean, onText: String, offText: String, onToggle: (Boolean) -> Unit, description: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(38.dp)
    Box(
        modifier
            .size(148.dp, 88.dp)
            .clickable(role = Role.Switch) { onToggle(!on) }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(148.dp, 76.dp)
                .background(if (on) C.Success else C.Locked, shape)
                .border(BorderStroke(4.dp, if (on) C.SuccessBorder else C.LockedBorder), shape),
        ) {
            Row(
                Modifier.align(if (on) Alignment.CenterStart else Alignment.CenterEnd).offset(x = if (on) 8.dp else (-8).dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (on) {
                    Box(Modifier.size(56.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { IconView(IconKind.Check, 34.dp, C.SuccessBorder) }
                    Spacer(Modifier.width(8.dp))
                    Text(onText, color = C.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(offText, color = C.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(56.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { IconView(IconKind.Cross, 30.dp, C.LockedBorder) }
                }
            }
        }
    }
}
