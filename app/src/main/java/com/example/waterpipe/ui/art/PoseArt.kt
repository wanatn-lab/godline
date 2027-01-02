package com.example.waterpipe.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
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
import com.example.waterpipe.domain.battle.Pose

/**
 * 2.5D pose pictures (battle mode only). Every picture of one kaiju shares one canvas size and one feet anchor,
 * so switching pose never makes the feet jump. Points are in picture pixels (estimated by eye from the artwork).
 * Kaiju without pictures here use the old single sprite.
 */
private class PoseSet(
    val ids: Map<Pose, Int>, val w: Int, val h: Int, val ax: Float, val ay: Float,
    val mouthRelease: Offset, val chest: Offset,
)

/** The idle picture's character height in picture pixels; used to turn pixels into screen units. */
private const val IDLE_PX = 420f

private val sets = mapOf(
    MonsterKind.Main to PoseSet(
        mapOf(Pose.Idle to R.drawable.battle_main_idle, Pose.Windup to R.drawable.battle_main_windup,
            Pose.Release to R.drawable.battle_main_release, Pose.Hit to R.drawable.battle_main_hit,
            Pose.Victory to R.drawable.battle_main_victory, Pose.Defeat to R.drawable.battle_main_defeat),
        564, 431, 256f, 427f, Offset(519f, 228f), Offset(302f, 187f)),
    MonsterKind.Crystal to PoseSet(
        mapOf(Pose.Idle to R.drawable.battle_crystal_idle, Pose.Windup to R.drawable.battle_crystal_windup,
            Pose.Release to R.drawable.battle_crystal_release, Pose.Hit to R.drawable.battle_crystal_hit,
            Pose.Victory to R.drawable.battle_crystal_victory, Pose.Defeat to R.drawable.battle_crystal_defeat),
        716, 453, 402f, 448f, Offset(657f, 175f), Offset(410f, 208f)),
)

fun hasPoseArt(kind: MonsterKind) = kind in sets

/** The loaded pose pictures and the three arena layers. */
class BattleArt(val poses: Map<MonsterKind, Map<Pose, ImageBitmap>>, val back: ImageBitmap, val mid: ImageBitmap, val ground: ImageBitmap)

@Composable
fun rememberBattleArt(): BattleArt {
    val poses = sets.mapValues { (_, s) -> s.ids.mapValues { (_, id) -> ImageBitmap.imageResource(id) } }
    return BattleArt(poses, ImageBitmap.imageResource(R.drawable.battle_arena_back),
        ImageBitmap.imageResource(R.drawable.battle_arena_mid), ImageBitmap.imageResource(R.drawable.battle_arena_ground))
}

private fun unit(h: Float) = h / IDLE_PX

/** Draws [pose] of [kind] with its feet at [feet]; [h] is the idle height on screen. [dir] -1 mirrors it. Does nothing without art. */
fun DrawScope.drawPose(art: BattleArt, kind: MonsterKind, pose: Pose, feet: Offset, h: Float, dir: Float, angle: Float = 0f, lift: Float = 0f) {
    val s = sets[kind] ?: return
    val img = art.poses[kind]?.get(pose) ?: return
    val k = unit(h)
    withTransform({
        translate(0f, lift)
        rotate(angle, pivot = feet)
        scale(dir, 1f, pivot = feet)
    }) {
        drawImage(img, IntOffset.Zero, IntSize(img.width, img.height),
            IntOffset((feet.x - s.ax * k).toInt(), (feet.y - s.ay * k).toInt()),
            IntSize((s.w * k).toInt(), (s.h * k).toInt()), filterQuality = FilterQuality.High)
    }
}

private fun point(s: PoseSet, p: Offset, feet: Offset, h: Float, dir: Float): Offset {
    val k = unit(h)
    return Offset(feet.x + dir * (p.x - s.ax) * k, feet.y + (p.y - s.ay) * k)
}

/** Where the attack leaves the mouth in the release pose, or null when [kind] has no pose art. */
fun poseMouth(kind: MonsterKind, feet: Offset, h: Float, dir: Float): Offset? = sets[kind]?.let { point(it, it.mouthRelease, feet, h, dir) }

/** Where an attack lands on [kind], or null when it has no pose art. */
fun poseChest(kind: MonsterKind, feet: Offset, h: Float, dir: Float): Offset? = sets[kind]?.let { point(it, it.chest, feet, h, dir) }

/** Three arena layers with a very small drift; the picture is a little larger than the screen so no edge shows. */
fun DrawScope.drawArenaLayers(art: BattleArt, time: Float) {
    fun layer(img: ImageBitmap, dx: Float) = drawImage(img, IntOffset.Zero, IntSize(img.width, img.height),
        IntOffset((-16f + dx).toInt(), -10), IntSize(1312, 820), filterQuality = FilterQuality.Medium)
    layer(art.back, kotlin.math.sin(time * 0.2f) * 4f)
    layer(art.mid, kotlin.math.sin(time * 0.2f) * 8f)
    layer(art.ground, 0f)
}
