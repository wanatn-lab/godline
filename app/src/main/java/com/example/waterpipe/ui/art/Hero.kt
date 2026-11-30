package com.example.waterpipe.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.waterpipe.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sin

/**
 * Nava, the hero (pictures from the user's set_01_hero: 640x640 frames, facing right, feet on the bottom edge).
 * The figure fills about 551 of the 640 pixel height.
 */
enum class HeroAnim { Idle, Walk, Prepare, Attack, Cheer, Sad }

/** Effect colour of the hero's sword slash (blue / blue-green). */
val HeroTint = Color(0xFF3FC7FF)

private val IDLE = intArrayOf(R.drawable.hero_idle_1, R.drawable.hero_idle_2)
private val WALK = intArrayOf(R.drawable.hero_walk_1, R.drawable.hero_walk_2, R.drawable.hero_walk_3, R.drawable.hero_walk_4)
private val PREPARE = intArrayOf(R.drawable.hero_prepare_1, R.drawable.hero_prepare_2)
private val ATTACK = intArrayOf(R.drawable.hero_attack_1, R.drawable.hero_attack_2)
private val CHEER = intArrayOf(R.drawable.hero_cheer_1, R.drawable.hero_cheer_2)
private val ALL = IDLE + WALK + PREPARE + ATTACK + CHEER + intArrayOf(R.drawable.hero_sad_1, R.drawable.hero_slash, R.drawable.hero_front)

object HeroSprites { val images = ConcurrentHashMap<Int, ImageBitmap>() }

@Composable
fun ProvideHeroSprites() {
    for (id in ALL) {
        val img = ImageBitmap.imageResource(id)
        SideEffect { HeroSprites.images[id] = img }
    }
}

/** Which picture to show: frames cycle with [time] (seconds); [u] 0..1 is the progress of a one-way animation (prepare). */
internal fun heroFrame(anim: HeroAnim, time: Float, u: Float = 0f): Int = when (anim) {
    HeroAnim.Idle -> IDLE[(time * 2f).toInt() % 2]
    HeroAnim.Walk -> WALK[(time * 8f).toInt() % 4]
    HeroAnim.Prepare -> PREPARE[if (u < 0.5f) 0 else 1]
    HeroAnim.Attack -> ATTACK[(time * 9f).toInt() % 2]
    HeroAnim.Cheer -> CHEER[(time * 4f).toInt() % 2]
    HeroAnim.Sad -> R.drawable.hero_sad_1
}

private const val FRAME = 640f
private const val FIGURE = 551f

private fun DrawScope.blit(img: ImageBitmap, left: Float, top: Float, size: Float, alpha: Float = 1f) {
    drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset(left.toInt(), top.toInt()), IntSize(size.toInt(), size.toInt()), alpha = alpha, filterQuality = FilterQuality.High)
}

/** Draws the hero with feet at [feet] and the figure [h] tall. [pose] (bob, lean, mirror) is applied about the feet. */
fun DrawScope.drawHero(anim: HeroAnim, feet: Offset, h: Float, pose: MonsterPose = MonsterPose(), time: Float = 0f, u: Float = 0f) {
    val img = HeroSprites.images[heroFrame(anim, time, u)] ?: return
    val size = h * FRAME / FIGURE
    withTransform({
        translate(0f, pose.lift)
        rotate(pose.angle, pivot = feet)
        scale(pose.scaleX, pose.scaleY, pivot = feet)
    }) { blit(img, feet.x - size / 2f, feet.y - size, size) }
}

/** The hero's blue slash flies from [from] to [to] while [p] goes 0..1 (three crescents one after another). */
fun DrawScope.drawHeroSlash(from: Offset, to: Offset, p: Float, time: Float) {
    val img = HeroSprites.images[R.drawable.hero_slash] ?: return
    for (j in 0..2) {
        val t = ((p - 0.05f - 0.22f * j) / 0.45f).coerceIn(0f, 1f)
        if (t <= 0f || t >= 1f) continue
        val pos = Offset(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t + 14f * sin(time * 10f + j))
        val size = 170f + 170f * t
        val alpha = minOf(1f, t * 6f) * (1f - t * t)
        blit(img, pos.x - size / 2f, pos.y - size / 2f, size, alpha)
    }
    // sparkle where the slash lands
    if (p > 0.3f) drawGlow(to, 70f + 14f * sin(time * 16f), HeroTint, 0.7f * minOf(1f, (p - 0.3f) * 5f))
}
