package com.example.waterpipe.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.waterpipe.R
import com.example.waterpipe.audio.SfxKind
import com.example.waterpipe.ui.art.HeroAnim
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.drawHero
import com.example.waterpipe.ui.art.drawKind
import com.example.waterpipe.ui.art.drawSilhouette
import com.example.waterpipe.ui.art.thaiName
import com.example.waterpipe.ui.components.ChunkyButton
import com.example.waterpipe.ui.components.DesignBox
import com.example.waterpipe.ui.components.Tone
import com.example.waterpipe.ui.components.at
import com.example.waterpipe.ui.components.rememberAnimationsEnabled
import com.example.waterpipe.ui.theme.C
import kotlin.math.PI
import kotlin.math.sin

private const val TOTAL_MS = 7000

/** Mystery fruit: the hero eats it, a flash, silhouettes spin like a slot machine, then the real form is revealed. */
@Composable
fun FruitRevealScreen(form: MonsterKind, isNew: Boolean, playSfx: (SfxKind) -> Unit, onNext: () -> Unit) {
    val anim = rememberAnimationsEnabled()
    val t = remember { Animatable(if (anim) 0f else 1f) }
    val order = remember(form) { (com.example.waterpipe.ui.art.legacyRewardPool.shuffled() + com.example.waterpipe.ui.art.legacyRewardPool.shuffled()).take(15) + form }
    LaunchedEffect(Unit) {
        if (anim) {
            playSfx(SfxKind.Bloom)
            t.animateTo(1f, tween(TOTAL_MS, easing = LinearEasing))
        } else playSfx(SfxKind.Roar)
    }
    LaunchedEffect(anim) {
        if (anim) {
            kotlinx.coroutines.delay((TOTAL_MS * 0.35f).toLong()); playSfx(SfxKind.Fire)
            kotlinx.coroutines.delay((TOTAL_MS * 0.45f).toLong()); playSfx(SfxKind.Roar)
        }
    }
    val p = t.value
    val clock = p * TOTAL_MS / 1000f
    DesignBox {
        Box(Modifier.at(0, 0, 1280, 800).background(Color(0xFF1B2A4A)))
        Canvas(Modifier.at(0, 0, 1280, 800)) {
            scale(density, Offset.Zero) {
                // eat phase: fruit flies from the middle to the hero's mouth
                val eat = seg(p, 0.18f, 0.35f)
                val heroAnim = if (p < 0.35f) HeroAnim.Cheer else HeroAnim.Idle
                drawHero(heroAnim, Offset(300f, 640f), 330f, time = clock)
                if (p < 0.35f) {
                    val bob = sin(clock * 6f) * 10f * (1f - eat)
                    val from = Offset(640f, 380f + bob); val to = Offset(340f, 470f)
                    val pos = Offset(from.x + (to.x - from.x) * eat, from.y + (to.y - from.y) * eat)
                    drawFruit(pos, 120f * (1f - 0.8f * eat), clock)
                }
                // slot machine of silhouettes
                val spin = seg(p, 0.45f, 0.8f)
                if (p >= 0.45f) {
                    val feet = Offset(850f, 640f)
                    if (p < 0.8f) {
                        val ease = 1f - (1f - spin) * (1f - spin)
                        val k = order[(ease * (order.size - 1)).toInt().coerceIn(0, order.size - 1)]
                        drawSilhouette(k, feet, 330f * k.h / 190f, Color(0xFF0B1226))
                    } else {
                        val pop = 1f + 0.12f * sin(((p - 0.8f) / 0.2f).coerceIn(0f, 1f) * PI.toFloat())
                        drawKind(form, feet, 330f * form.h / 190f * pop, time = clock)
                    }
                }
                // flash
                val f = seg(p, 0.33f, 0.47f)
                if (f in 0.001f..0.999f) drawRect(Color.White.copy(alpha = sin(f * PI.toFloat())), size = Size(1280f, 800f))
            }
        }
        Text(stringResource(if (p < 0.45f) R.string.fruit_sub else R.string.fruit_title), color = Color.White, fontSize = 48.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(140, 40, 1000, 80))
        if (p >= 0.82f) {
            Text(form.thaiName, color = form.tint, fontSize = 56.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.at(540, 650, 620, 80))
            if (isNew) Box(
                Modifier.at(1000, 180, 180, 80).background(Color(0xFFFFC21A), RoundedCornerShape(40.dp)).border(4.dp, Color(0xFFB07A00), RoundedCornerShape(40.dp)),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) { Text(stringResource(R.string.fruit_new), color = C.TextBrown, fontSize = 36.sp, fontWeight = FontWeight.Bold) }
        }
        if (p >= 0.95f) ChunkyButton(stringResource(R.string.fruit_next), onNext, 330f, 100f, Tone.Primary, Modifier.at(60, 670, 330, 110), fontSize = 38)
    }
}

private fun seg(v: Float, a: Float, b: Float) = ((v - a) / (b - a)).coerceIn(0f, 1f)

/** An original mystery fruit: golden body, teal swirl bands, green leaf. */
private fun DrawScope.drawFruit(c: Offset, r: Float, clock: Float) {
    drawCircle(Color(0xFFFFB627), r, c)
    drawCircle(Color(0xFFFFE08A), r * 0.55f, Offset(c.x - r * 0.3f, c.y - r * 0.3f), alpha = 0.55f)
    for (i in 0 until 4) {
        val rr = r * (0.35f + i * 0.2f)
        drawArc(Color(0xFF1FB5A5), startAngle = 200f + i * 40f + clock * 20f, sweepAngle = 110f, useCenter = false,
            topLeft = Offset(c.x - rr, c.y - rr), size = Size(rr * 2, rr * 2), style = Stroke(width = r * 0.09f))
    }
    drawCircle(Color(0xFF8A5A00), r, c, style = Stroke(width = r * 0.06f))
    drawRect(Color(0xFF5B3A12), Offset(c.x - r * 0.05f, c.y - r * 1.25f), Size(r * 0.1f, r * 0.3f))
    drawOval(Color(0xFF3FB55A), Offset(c.x + r * 0.02f, c.y - r * 1.35f), Size(r * 0.55f, r * 0.28f))
}

/** Shown when a chapter had mistakes: no fruit this time. */
@Composable
fun RoundEndScreen(onAgain: () -> Unit, onBack: () -> Unit) {
    DesignBox {
        Box(Modifier.at(0, 0, 1280, 800).background(C.Dim))
        Box(Modifier.at(240, 160, 800, 480).background(Color.White, RoundedCornerShape(48.dp)).border(6.dp, C.WoodBorder, RoundedCornerShape(48.dp))) {
            Text(stringResource(R.string.round_title), color = C.TextBrown, fontSize = 56.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.at(40, 50, 720, 90))
            Text(stringResource(R.string.round_hint), color = C.Ink, fontSize = 32.sp, textAlign = TextAlign.Center, modifier = Modifier.at(60, 180, 680, 120))
            ChunkyButton(stringResource(R.string.round_again), onAgain, 340f, 104f, Tone.Primary, Modifier.at(40, 330, 340, 112), fontSize = 36)
            ChunkyButton(stringResource(R.string.round_back), onBack, 340f, 104f, Tone.Secondary, Modifier.at(420, 330, 340, 112), fontSize = 36)
        }
    }
}
