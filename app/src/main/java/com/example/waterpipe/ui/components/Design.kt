package com.example.waterpipe.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.waterpipe.ui.art.GardenBackground

const val DESIGN_W = 1280f
const val DESIGN_H = 800f

/** Lays content out on a fixed 1280x800 dp canvas and scales it uniformly to fit the screen (SPEC §3). */
@Composable
fun DesignBox(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        GardenBackground(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val s = minOf(maxWidth.value / DESIGN_W, maxHeight.value / DESIGN_H)
            Box(
                Modifier
                    .requiredSize(DESIGN_W.dp, DESIGN_H.dp)
                    .graphicsLayer { scaleX = s; scaleY = s },
                content = content,
            )
        }
    }
}

/** Places a child at an absolute position inside the design canvas. */
fun Modifier.at(x: Float, y: Float, w: Float, h: Float): Modifier =
    this.offset(x.dp, y.dp).size(w.dp, h.dp)

fun Modifier.at(x: Int, y: Int, w: Int, h: Int): Modifier = at(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat())

/** False when the user turned system animations off; decorative loops are then skipped (SPEC §2). */
fun animationsEnabled(context: Context): Boolean =
    try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    } catch (_: Throwable) {
        true
    }

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember { animationsEnabled(context) }
}

/** 0..1 looping value (or a constant 1 when animations are off). */
@Composable
fun rememberPulse(periodMs: Int = 900): State<Float> {
    val on = rememberAnimationsEnabled()
    if (!on) return remember { mutableStateOf(1f) }
    val t = rememberInfiniteTransition(label = "pulse")
    return t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs), RepeatMode.Reverse),
        label = "pulseValue",
    )
}
