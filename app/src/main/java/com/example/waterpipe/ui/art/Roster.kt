package com.example.waterpipe.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.waterpipe.R
import com.example.waterpipe.audio.SfxKind
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

/** A wing that can be flapped: [poly] is the wing outline as x,y pairs (fractions of the picture), turning about ([px], [py]). */
class WingRig(val poly: FloatArray, val px: Float, val py: Float, val sign: Float)

private val BIRD_RIG = listOf(
    WingRig(floatArrayOf(0.50f, 0.13f, 0.57f, 0.15f, 0.56f, 0.30f, 0.52f, 0.38f, 0.49f, 0.50f, 0.38f, 0.56f, 0.25f, 0.58f, 0.12f, 0.64f, 0.07f, 0.70f, 0.12f, 0.52f, 0.20f, 0.32f, 0.33f, 0.17f), 0.50f, 0.38f, 1f),
    WingRig(floatArrayOf(0.84f, 0.20f, 0.93f, 0.21f, 0.99f, 0.35f, 0.97f, 0.60f, 0.90f, 0.78f, 0.82f, 0.70f, 0.80f, 0.50f, 0.80f, 0.30f), 0.80f, 0.38f, -1f),
)

private val DRAGON_RIG = listOf(
    WingRig(floatArrayOf(0.0f, 0.15f, 0.12f, 0.02f, 0.34f, 0.0f, 0.47f, 0.18f, 0.50f, 0.40f, 0.50f, 0.52f, 0.40f, 0.55f, 0.28f, 0.50f, 0.18f, 0.50f, 0.05f, 0.40f), 0.52f, 0.50f, 1f),
    WingRig(floatArrayOf(0.54f, 0.42f, 0.56f, 0.25f, 0.64f, 0.16f, 0.80f, 0.04f, 0.97f, 0.05f, 1.0f, 0.14f, 0.92f, 0.22f, 0.85f, 0.27f, 0.74f, 0.30f, 0.66f, 0.34f, 0.60f, 0.48f), 0.55f, 0.50f, -1f),
)

/**
 * The monsters. Each has its own picture (res/drawable-nodpi), height on stage, mouth position (fractions of the picture),
 * effect colour, attack sound and whether it flies (flying ones flap their wings).
 */
enum class MonsterKind(
    val res: Int, val aspect: Float, val h: Float, val flies: Boolean,
    val mx: Float, val my: Float, val tint: Color, val sfx: SfxKind, val rig: List<WingRig> = emptyList(),
) {
    Main(R.drawable.monster, 903f / 900f, 190f, false, 0.877f, 0.198f, Color(0xFFFFB347), SfxKind.Fire),
    Bird(R.drawable.monster_bird, 686f / 720f, 230f, true, 0.93f, 0.12f, Color(0xFF9FF3E8), SfxKind.Wind, BIRD_RIG),
    Dragon(R.drawable.monster_dragon, 720f / 469f, 175f, true, 0.91f, 0.45f, Color(0xFFFF4A3A), SfxKind.Fireball, DRAGON_RIG),
    Stone(R.drawable.monster_stone, 720f / 346f, 150f, false, 0.85f, 0.67f, Color(0xFFFFB020), SfxKind.Crystal),
    Gorilla(R.drawable.monster_gorilla, 720f / 574f, 175f, false, 0.745f, 0.27f, Color(0xFFB8BEC9), SfxKind.Boulder),
    Emerald(R.drawable.monster_emerald, 704f / 720f, 190f, false, 0.88f, 0.19f, Color(0xFF5CFF6E), SfxKind.Beam),
    Violet(R.drawable.monster_violet, 716f / 720f, 190f, false, 0.90f, 0.195f, Color(0xFFD65CFF), SfxKind.Thunder),
    Abyss(R.drawable.monster_abyss, 700f / 720f, 185f, false, 0.93f, 0.115f, Color(0xFF2FE6C8), SfxKind.Tide),
    Lava(R.drawable.monster_lava, 712f / 720f, 190f, false, 0.90f, 0.12f, Color(0xFFFF7A1A), SfxKind.Meteor),
    Tidal(R.drawable.monster_tidal, 1.5f, 190f, false, 0.88f, 0.16f, Color(0xFF2FE6C8), SfxKind.Tide),
    Crystal(R.drawable.monster_crystal, 1.5f, 190f, false, 0.88f, 0.16f, Color(0xFFD65CFF), SfxKind.Thunder),
}

/** Preserve the pre-existing word-round reward pool when adding round characters. */
val legacyRewardPool: List<MonsterKind> = MonsterKind.entries.filterNot {
    it == MonsterKind.Tidal || it == MonsterKind.Crystal
}

/** Select one lead for a new handwriting round. */
fun chooseRoundMonster(random: kotlin.random.Random = kotlin.random.Random.Default): MonsterKind =
    MonsterKind.entries.random(random)

/** The loaded pictures, filled in by [ProvideSprites]. */
object Sprites {
    val images = ConcurrentHashMap<MonsterKind, ImageBitmap>()
}

@Composable
fun ProvideSprites() {
    for (k in MonsterKind.entries) {
        val img = ImageBitmap.imageResource(k.res)
        SideEffect { Sprites.images[k] = img }
    }
}

private fun polygon(p: FloatArray, left: Float, top: Float, w: Float, h: Float) = Path().apply {
    moveTo(left + p[0] * w, top + p[1] * h)
    var i = 2
    while (i < p.size) { lineTo(left + p[i] * w, top + p[i + 1] * h); i += 2 }
    close()
}

private fun DrawScope.drawSprite(img: ImageBitmap, left: Float, top: Float, w: Float, h: Float) {
    drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset(left.toInt(), top.toInt()), IntSize(w.toInt(), h.toInt()), filterQuality = FilterQuality.High)
}

/** Wing flap amplitude in degrees. [flap] runs -1..1. */
private const val WING_DEGREES = 9f

/** Draws [kind] with its feet (bottom centre of the picture) at [feet] and [h] tall, facing right. Flying kinds flap with [flap]. */
fun DrawScope.drawKind(kind: MonsterKind, feet: Offset, h: Float, pose: MonsterPose = MonsterPose(), time: Float = 0f, flap: Float = 0f) {
    if (kind == MonsterKind.Main) { drawMonster(feet, h, 0f, time, pose); return }
    val img = Sprites.images[kind] ?: return
    val w = h * kind.aspect
    val left = feet.x - w / 2f
    val top = feet.y - h
    withTransform({
        translate(0f, pose.lift)
        rotate(pose.angle, pivot = feet)
        scale(pose.scaleX, pose.scaleY, pivot = feet)
    }) {
        if (kind.rig.isEmpty() || flap == 0f) {
            drawSprite(img, left, top, w, h)
        } else {
            // body with the wings cut out, then each wing turned about its shoulder
            val all = Path()
            for (r in kind.rig) all.addPath(polygon(r.poly, left, top, w, h))
            clipPath(all, ClipOp.Difference) { drawSprite(img, left, top, w, h) }
            for (r in kind.rig) {
                rotate(flap * r.sign * WING_DEGREES, pivot = Offset(left + r.px * w, top + r.py * h)) {
                    clipPath(polygon(r.poly, left, top, w, h)) { drawSprite(img, left, top, w, h) }
                }
            }
        }
    }
}

/** Where the attack leaves the mouth, following the same transform as [drawKind]. */
fun kindMouth(kind: MonsterKind, feet: Offset, h: Float, pose: MonsterPose = MonsterPose()): Offset {
    val w = h * kind.aspect
    val x = (kind.mx - 0.5f) * w * pose.scaleX
    val y = -(1f - kind.my) * h * pose.scaleY
    val r = pose.angle * kotlin.math.PI.toFloat() / 180f
    return Offset(feet.x + x * cos(r) - y * sin(r), feet.y + pose.lift + x * sin(r) + y * cos(r))
}

/** Thai names of the forms Nava can change into. */
val MonsterKind.thaiName: String get() = when (this) {
    MonsterKind.Main -> "มอนสเตอร์ไฟ"
    MonsterKind.Bird -> "นกพายุ"
    MonsterKind.Dragon -> "มังกรไฟ"
    MonsterKind.Stone -> "หินยักษ์"
    MonsterKind.Gorilla -> "กอริลลาพลัง"
    MonsterKind.Emerald -> "มรกตเรืองแสง"
    MonsterKind.Violet -> "ม่วงสายฟ้า"
    MonsterKind.Abyss -> "มังกรเหวลึก"
    MonsterKind.Lava -> "ลาวาเดือด"
    MonsterKind.Tidal -> "ไคจูทะเล"
    MonsterKind.Crystal -> "ไคจูคริสตัล"
}

/** How likely a form is in the mystery fruit draw: bigger = more common. */
val MonsterKind.rarityWeight: Int get() = when (this) {
    MonsterKind.Main, MonsterKind.Stone, MonsterKind.Gorilla -> 3
    MonsterKind.Bird, MonsterKind.Emerald, MonsterKind.Violet, MonsterKind.Lava -> 2
    MonsterKind.Dragon, MonsterKind.Abyss, MonsterKind.Tidal, MonsterKind.Crystal -> 1
}

/** A flat single-colour shape of [kind] (for the "who is it?" reveal), feet at [feet], [h] tall. */
fun DrawScope.drawSilhouette(kind: MonsterKind, feet: Offset, h: Float, color: Color) {
    val img = Sprites.images[kind] ?: return
    val w = h * kind.aspect
    drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset((feet.x - w / 2f).toInt(), (feet.y - h).toInt()),
        IntSize(w.toInt(), h.toInt()), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(color), filterQuality = FilterQuality.High)
}
