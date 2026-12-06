package com.example.waterpipe.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.waterpipe.ui.art.HeroAnim
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.drawHero
import com.example.waterpipe.ui.art.drawHeroSlash
import com.example.waterpipe.ui.art.drawMonster
import com.example.waterpipe.ui.art.monsterMouth
import com.example.waterpipe.ui.art.MonsterPose
import com.example.waterpipe.ui.art.drawAttack
import com.example.waterpipe.ui.art.drawKind
import com.example.waterpipe.ui.art.kindMouth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Helpers that join in when letters are traced cleanly in a row: 0 helpers for streak 1, 1 for streak 2, 2 for streak 3 or more. */
internal fun helperCount(streak: Int) = (streak - 1).coerceIn(0, 2)

/** Which helpers come, fixed per letter so a replay shows the same friends. */
internal fun pickHelpers(letterId: Int, count: Int, exclude: MonsterKind? = null): List<MonsterKind> =
    MonsterKind.entries.filter { it != MonsterKind.Main && it != exclude }.shuffled(Random(letterId * 31 + 7)).take(count)

/** When (on the outcome timeline) helper [i] starts its attack; every attack ends at 0.5. */
internal fun helperStart(i: Int) = 0.36f + 0.05f * i

private fun s01(c: Float, a: Float, b: Float) = ((c - a) / (b - a)).coerceIn(0f, 1f)
private fun smooth01(x: Float) = x * x * (3 - 2 * x)

private fun restSpot(i: Int, kind: MonsterKind): Offset =
    if (kind.flies) Offset(if (i == 0) 740f else 840f, if (i == 0) 480f else 410f)
    else Offset(if (i == 0) 430f else 290f, 720f)

/** The helper's own way of moving: flyers hover, the stone one stomps, the gorilla sways and rears, and so on. */
private fun helperPose(kind: MonsterKind, arriving: Boolean, p: Float, t: Float): MonsterPose = when {
    arriving && kind.flies -> MonsterPose(angle = 6f, lift = 6f * sin(t * 4f))
    arriving -> MonsterPose(angle = 4f, lift = -6f * abs(sin(t * 10f)))
    else -> when (kind) {
        MonsterKind.Bird -> MonsterPose(angle = -6f * sin(p * PI.toFloat()), lift = 10f * sin(t * 3f))
        MonsterKind.Dragon -> MonsterPose(angle = 4f * sin(t * 5f), lift = 8f * sin(t * 3f))
        MonsterKind.Stone -> MonsterPose(scaleX = 1f + 0.1f * s01(p, 0.1f, 0.3f), scaleY = 1f - 0.12f * s01(p, 0.1f, 0.3f) + 0.15f * s01(p, 0.3f, 0.4f), lift = -4f * abs(sin(t * 12f)))
        MonsterKind.Gorilla -> MonsterPose(angle = if (p < 0.2f) -10f else 4f * sin(t * 6f), scaleY = 1f + 0.04f * sin(t * 5f))
        MonsterKind.Emerald -> MonsterPose(angle = 5f + 1.5f * sin(t * 4f))
        MonsterKind.Violet -> MonsterPose(angle = 2f * sin(t * 9f), lift = -14f + 5f * sin(t * 6f))
        MonsterKind.Abyss -> MonsterPose(angle = if (p < 0.25f) -7f else 3f + 3f * sin(t * 5f), lift = -3f * abs(sin(t * 9f)), scaleX = 1f + 0.03f * sin(t * 4f))
        MonsterKind.Lava -> MonsterPose(scaleY = 1f + 0.05f * sin(t * 6f), angle = 2f * sin(t * 14f))
        MonsterKind.Tidal -> MonsterPose(angle = 3f * sin(t * 3f))
        MonsterKind.Crystal -> MonsterPose(angle = 2f * sin(t * 5f))
        MonsterKind.Main -> MonsterPose()
    }
}

/** Draws the helpers walking or flying in from the left, then attacking in their own window. [c] runs 0..1 over the clean outcome. */
internal fun DrawScope.drawHelpers(helpers: List<MonsterKind>, c: Float, target: Offset, time: Float, animated: Boolean) {
    helpers.forEachIndexed { i, kind ->
        val rest = restSpot(i, kind)
        val arrive = smooth01(s01(c, 0.04f * i, 0.3f))
        val from = if (kind.flies) Offset(-200f, 120f) else Offset(-160f, 720f)
        val pos = Offset(from.x + (rest.x - from.x) * arrive, from.y + (rest.y - from.y) * arrive)
        val p = s01(c, helperStart(i), 0.5f)
        val pose = if (animated) helperPose(kind, arrive < 1f, p, time) else MonsterPose()
        val flap = if (kind.flies && animated) sin(time * 16f) else 0f
        drawKind(kind, pos, kind.h, pose, time, flap)
        if (p > 0f) drawAttack(kind, kindMouth(kind, pos, kind.h, pose), target, p, time)
    }
}

/**
 * The lead character and its attack. [form] null = Nava the hero (sword slash); otherwise a monster form from the mystery fruit.
 * [phase]: 0 writing, 1 clean (attack), 2 mistakes (walks up and back). [c] is the outcome timeline 0..1.
 */
internal fun DrawScope.drawLead(
    form: MonsterKind?, phase: Int, c: Float, feet: Offset, h: Float, pose: MonsterPose,
    moving: Boolean, mouth: Float, time: Float, target: Offset,
) {
    val p = if (phase == 1) s01(c, 0.34f, 0.75f) else 0f   // attack progress
    val attacking = phase == 1 && p > 0f && p < 1f
    if (form == null) {
        val anim = when {
            phase == 0 -> if (moving) HeroAnim.Walk else HeroAnim.Idle
            phase == 1 -> when {
                c < 0.25f -> HeroAnim.Walk
                c < 0.34f -> HeroAnim.Prepare
                c < 0.75f -> HeroAnim.Attack
                else -> HeroAnim.Cheer
            }
            else -> if (c in 0.43f..0.55f) HeroAnim.Sad else HeroAnim.Walk
        }
        drawHero(anim, feet, h, pose, time, if (anim == HeroAnim.Prepare) s01(c, 0.25f, 0.34f) else 0f)
        if (attacking) drawHeroSlash(Offset(feet.x + 80f, feet.y - h * 0.45f), target, p, time)
        return
    }
    val size = h * form.h / 190f
    if (form == MonsterKind.Main) {
        drawMonster(feet, size, mouth, time, pose)
        if (attacking) drawAttack(form, monsterMouth(feet, size, pose), target, p, time)
    } else {
        drawKind(form, feet, size, pose, time, if (form.flies) sin(time * 16f) else 0f)
        if (attacking) drawAttack(form, kindMouth(form, feet, size, pose), target, p, time)
    }
}
