package com.example.waterpipe.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.sin

/**
 * A cartoon tower block standing on [base] (bottom centre). [collapse] 0 = standing, 1 = a pile of rubble.
 * The tower sinks from the top while the rubble grows, with a little shake while it falls.
 */
fun DrawScope.drawBuilding(base: Offset, w: Float, h: Float, collapse: Float, time: Float) {
    val c = collapse.coerceIn(0f, 1f)
    val shake = if (c in 0.02f..0.98f) sin(time * 60f) * 4f * (1f - c) else 0f
    val left = base.x - w / 2f + shake
    val visibleH = h * (1f - c * 0.94f)
    clipRect(left - 20f, base.y - h - 30f, left + w + 20f, base.y) {
        val top = base.y - visibleH
        val body = Brush.verticalGradient(listOf(Color(0xFFB7C4D6), Color(0xFF8798B3)), top, base.y)
        drawRoundRect(body, Offset(left, top), Size(w, visibleH), CornerRadius(10f))
        drawRoundRect(Color(0xFF3D4A66), Offset(left, top), Size(w, visibleH), CornerRadius(10f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
        // roof
        drawRect(Color(0xFF6C7A96), Offset(left - 8f, top - 14f), Size(w + 16f, 16f))
        // windows (some go dark as it falls)
        val cols = 3
        val rows = 6
        val ww = w / (cols * 2f)
        val wh = h / (rows * 2.2f)
        for (r in 0 until rows) for (k in 0 until cols) {
            val wx = left + ww * (0.5f + k * 2f)
            val wy = base.y - h + h * 0.07f + r * wh * 2.1f
            if (wy < top) continue
            val lit = c < 0.1f && ((r + k) % 2 == 0)
            drawRoundRect(if (lit) Color(0xFFFFE680) else Color(0xFF4A5B7C), Offset(wx, wy), Size(ww, wh), CornerRadius(5f))
        }
        drawRect(Color(0xFF5A3410), Offset(base.x - w * 0.09f + shake, base.y - h * 0.09f), Size(w * 0.18f, h * 0.09f))
    }
    // rubble
    if (c > 0f) {
        val r = h * 0.18f * c
        val rocks = listOf(-0.35f, -0.15f, 0.05f, 0.25f, 0.4f, -0.05f)
        rocks.forEachIndexed { i, dx ->
            drawCircle(if (i % 2 == 0) Color(0xFF7A879E) else Color(0xFF5E6C86), r * (0.55f + 0.1f * (i % 3)), Offset(base.x + dx * w, base.y - r * (0.35f + 0.1f * (i % 2))))
        }
    }
}
