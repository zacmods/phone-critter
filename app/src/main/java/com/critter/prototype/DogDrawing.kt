package com.critter.prototype

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// The critter's bodies, drawn entirely in code so they can move and change expression freely. Only
// drawing calls in here, no screens, so devcheck/dogs.sh can draw every pose as a picture. DogView.kt
// (the play area) and VisitView.kt (visits in the main look) put it on screen.
//
// Every body is the same four-legged skeleton with different ears, tail, snout, eyes and coat
// (Species, below), so each one gets every pose and every visit. A body that isn't four-legged (an
// owl, a dragon) would need a skeleton of its own. All of these are stand-ins until the art
// direction is decided (Nov 15, 2026).
//
// It's drawn in a square, 100 units to a side, with its feet at (50, 92) for the front and side
// views, and its middle at (50, 50) seen from above, head toward the top.

internal val Fur = Color(0xFFD9A066)
internal val FurDark = Color(0xFFB07A3F)
internal val Ear = Color(0xFF9C6331)
internal val Cream = Color(0xFFF6E3C6)
internal val Ink = Color(0xFF3A2A20)
internal val Collar = Color(0xFFE0524A)
internal val Tag = Color(0xFFF2C14E)
internal val Tongue = Color(0xFFF08A9A)
internal val Blush = Color(0xFFF4A3A3)
private val Bowl = Color(0xFF4F7CAC)
private val Kibble = Color(0xFF8A5A2B)

enum class EarKind { Floppy, Pointed }
enum class TailKind { Wag, Long, Bushy }

/**
 * A body the critter can wear (from 0.24). [legs] null means the same as its fur; [eyes] null means
 * dark round eyes, a colour means an iris with a slit pupil. [earHeight] is for pointed ears.
 * [width] is its body's width facing you (the dog's is 38).
 */
enum class Species(
    val id: String,
    val label: String,
    val fur: Color,
    val furDark: Color,
    val ear: Color,
    val cream: Color,
    val legs: Color?,
    val paws: Color,
    val ears: EarKind,
    val earHeight: Float,
    val innerEar: Color,
    val earTips: Color?,
    val tail: TailKind,
    val tailTip: Color,
    val collar: Color?,
    val tag: Color?,
    val eyes: Color?,
    val width: Float,
    val stripes: Boolean,
) {
    Dog(
        "dog", "Dog", Fur, FurDark, Ear, Cream, legs = null, paws = Cream,
        ears = EarKind.Floppy, earHeight = 0f, innerEar = Ear, earTips = null, tail = TailKind.Wag, tailTip = FurDark,
        collar = Collar, tag = Tag, eyes = null, width = 38f, stripes = false,
    ),

    // A grey tabby with green eyes, a blue collar and a little bell.
    Cat(
        "cat", "Cat", Color(0xFFA2A8B0), Color(0xFF6E747D), Color(0xFFA2A8B0), Color(0xFFF2EFEA), legs = null, paws = Color(0xFFF2EFEA),
        ears = EarKind.Pointed, earHeight = 17f, innerEar = Color(0xFFF0B7BF), earTips = null, tail = TailKind.Long, tailTip = Color(0xFF6E747D),
        collar = Color(0xFF4F7CAC), tag = Color(0xFFF2C14E), eyes = Color(0xFF9BC53D), width = 34f, stripes = true,
    ),

    // A red fox: white cheeks and tail tip, dark socks and ear tips, amber eyes. No collar.
    Fox(
        "fox", "Fox", Color(0xFFE2783A), Color(0xFFB2541F), Color(0xFFE2783A), Color(0xFFFBF2E6), legs = Color(0xFF4E3328), paws = Color(0xFF4E3328),
        ears = EarKind.Pointed, earHeight = 22f, innerEar = Color(0xFFFBF2E6), earTips = Color(0xFF4E3328), tail = TailKind.Bushy, tailTip = Color(0xFFFBF2E6),
        collar = null, tag = null, eyes = Color(0xFFE8A43A), width = 35f, stripes = false,
    ),
    ;

    /** Its nose: the cat's is small and pink, the others' dark. */
    val nose: Color get() = if (this == Cat) Color(0xFFE88E9A) else Ink

    /** Panting with its tongue out: dogs and foxes do, cats don't. */
    val pants: Boolean get() = this != Cat

    companion object {
        fun byId(id: String?): Species = entries.firstOrNull { it.id == id } ?: Dog
    }
}

/**
 * Everything about the dog at one moment. [t], [wag], [breath] and [stride] are running clocks.
 * [turn] goes from facing you (0) to side-on (1); [view] Above draws it from straight overhead instead.
 * [facingRight] mirrors it. [look] is where its eyes go (in screen terms: it's un-mirrored here).
 */
data class DogPose(
    val mood: Mood,
    val t: Float,
    val wag: Float,
    val breath: Float,
    val stride: Float = 0f,
    val view: BodyView = BodyView.Front,
    val turn: Float = 0f,
    val facingRight: Boolean = false,
    val look: Look = Look(0f, 0f, 0f),
    /** Front: nose to the ground. Side or above: head down, sniffing along. */
    val sniffing: Boolean = false,
    /** 0 on the ground, 1 at the top of a walking hop. */
    val hop: Float = 0f,
    /** The morning stretch or a play bow (0 to 1), and the yawn in the stretch. */
    val stretch: Float = 0f,
    val yawn: Boolean = false,
    /** Sideways scale while turning in a circle (bedtime, or chasing its tail). */
    val circle: Float? = null,
    /** Above: degrees clockwise from facing up the screen. */
    val heading: Float = 0f,
    /** Front: a paw raised beside its head ([pawUp] 0 down to 1 up) and batting ([bat] 0 cocked, 1 at the hit). */
    val pawUp: Float = 0f,
    val bat: Float = 0f,
    /** Side: the near front paw swiping forward, 0 down to 1 at the hit. */
    val reach: Float = 0f,
    val running: Boolean = false,
    /** Front: scratching behind an ear, 0 to 1 how far into it, and its own clock. */
    val scratch: Float = 0f,
    /** Side: low before a pounce, 0 to 1. */
    val crouch: Float = 0f,
    /** Front: a full-body shake, -1 to 1. */
    val shake: Float = 0f,
    /** Front: rolling over, in degrees. */
    val roll: Float = 0f,
    /** Off the ground by this many units (a leap). */
    val lift: Float = 0f,
    /** Above: curled up asleep. */
    val curled: Boolean = false,
    /** Front: eyes shut in a happy curve (a good scratch, a roll). */
    val happyEyes: Boolean = false,
    /** Which body it's wearing. */
    val species: Species = Species.Dog,
)

internal fun sleeping(m: Mood) = m == Mood.Napping || m == Mood.Bedtime || m == Mood.Resting || m == Mood.Private

private fun DrawScope.oval(color: Color, cx: Float, cy: Float, w: Float, h: Float, alpha: Float = 1f) {
    drawOval(color, topLeft = Offset(cx - w / 2f, cy - h / 2f), size = Size(w, h), alpha = alpha)
}

/** A triangle, for pointed ears. */
private fun DrawScope.triangle(color: Color, a: Offset, b: Offset, c: Offset) {
    drawPath(Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }, color)
}

private fun lerp(a: Offset, b: Offset, f: Float) = Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)

/**
 * A pointed ear: [inner] and [outer] are the ends of its base on the head, [tip] its point. Drawn with
 * its inside showing, and a dark tip for a fox.
 */
private fun DrawScope.pointedEar(k: Species, inner: Offset, outer: Offset, tip: Offset) {
    triangle(k.ear, inner, outer, tip)
    val middle = Offset((inner.x + outer.x + tip.x) / 3f, (inner.y + outer.y + tip.y) / 3f)
    triangle(k.innerEar, lerp(middle, inner, 0.6f), lerp(middle, outer, 0.6f), lerp(middle, tip, 0.75f))
    k.earTips?.let { dark -> triangle(dark, tip, lerp(tip, inner, 0.32f), lerp(tip, outer, 0.32f)) }
}

/** A tail along a gentle curve from [base] through [bend] to [tip], in its own style. */
private fun DrawScope.tailCurve(k: Species, base: Offset, bend: Offset, tip: Offset, u: Float) {
    val path = Path().apply {
        moveTo(base.x, base.y)
        quadraticBezierTo(bend.x, bend.y, tip.x, tip.y)
    }
    when (k.tail) {
        TailKind.Wag -> drawPath(path, k.furDark, style = Stroke(width = 5f * u, cap = StrokeCap.Round))
        TailKind.Long -> drawPath(path, k.furDark, style = Stroke(width = 4.2f * u, cap = StrokeCap.Round))
        TailKind.Bushy -> {
            drawPath(path, k.fur, style = Stroke(width = 10f * u, cap = StrokeCap.Round))
            drawCircle(k.tailTip, radius = 4.8f * u, center = tip)
        }
    }
}

/** Whiskers: three a side for a cat, two fainter for a fox, none for a dog. [dir] -1 draws only the left ones (side view). */
private fun DrawScope.whiskers(k: Species, x: Float, y: Float, u: Float, sides: List<Float> = listOf(-1f, 1f)) {
    val count = when (k) { Species.Cat -> 3; Species.Fox -> 2; else -> return }
    val alpha = if (k == Species.Cat) 0.55f else 0.35f
    for (s in sides) for (i in 0 until count) {
        val spread = (i - (count - 1) / 2f) * 3.4f
        drawLine(Ink, Offset(x + s * 4f * u, y + spread * 0.25f * u), Offset(x + s * 17f * u, y + spread * u), 0.5f * u, StrokeCap.Round, alpha = alpha)
    }
}

/** Draws the dog (or whichever body it's wearing) as [p] says, in this drawing's square. */
fun DrawScope.drawDog(p: DogPose) {
    if (p.view == BodyView.Above) {
        drawDogAbove(p)
        return
    }
    val u = min(size.width, size.height) / 100f
    val cx = size.width / 2f
    val gy = size.height * FEET_Y
    val side = p.circle == null && showsSide(p.turn)
    val hop = p.hop
    val up = hop * 6f * u + p.lift * u

    // The shadow stays on the ground and shrinks a little when the dog is in the air. Longer side-on.
    val air = (hop + p.lift / 30f).coerceIn(0f, 1f)
    oval(Color.Black, cx, gy, ((if (side) 62f else 52f) - 14f * air) * u, 5f * u, alpha = 0.18f - 0.08f * air)

    // Turning (or turning in a circle) squeezes the drawing sideways; a minus sign mirrors it.
    val facing = if (p.facingRight) -1f else 1f
    val squeeze = p.circle ?: (turnSqueeze(p.turn) * facing)
    // Looking somewhere: undo the mirroring so it looks the right way on screen.
    val shownLook = if (squeeze < 0f) p.look.copy(x = -p.look.x) else p.look
    // While turning in a circle before bed it's still awake enough to have its eyes open.
    val shownMood = if (p.circle != null && sleeping(p.mood)) Mood.Sleepy else p.mood
    val middle = Offset(cx, gy - 25f * u)

    translate(top = -up) {
        rotate(p.roll, pivot = middle) {
            rotate(p.shake * 9f, pivot = Offset(cx, gy - 18f * u)) {
                scale(scaleX = squeeze, scaleY = 1f - 0.22f * p.crouch, pivot = Offset(cx, gy)) {
                    if (side) {
                        drawDogSide(p, shownMood)
                    } else {
                        drawDogBody(p, shownMood, shownLook)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDogBody(p: DogPose, mood: Mood, look: Look) {
    val k = p.species
    val Fur = k.fur
    val FurDark = k.furDark
    val Cream = k.cream
    val Legs = k.legs ?: Fur
    val u = min(size.width, size.height) / 100f
    val cx = size.width / 2f
    val gy = size.height * FEET_Y
    val t = p.t
    val breath = sin(p.breath)
    val stretch = p.stretch
    val sniffing = p.sniffing && (mood == Mood.Happy || mood == Mood.Sleepy)
    val scratching = p.scratch > 0f
    val happyShut = p.happyEyes || scratching

    // Head position and tilt depend on mood. Sniffing puts the nose down near the ground.
    val headBob = if (sniffing) 7f * u + sin(t * 9f) * 1.2f * u else when (mood) {
        Mood.Eating -> (sin(t * 8f) + 1f) * 2.5f * u + 3f * u
        Mood.Excited -> -abs(sin(t * 10f)) * 3f * u
        Mood.Alert -> -2.5f * u // head up
        Mood.Wary -> 3f * u // head low
        Mood.Napping, Mood.Bedtime, Mood.Resting -> 6f * u + breath * 0.6f * u
        Mood.Private -> 1f * u + breath * 0.4f * u
        Mood.Sleepy -> 2f * u + breath * 0.5f * u
        Mood.Happy -> sin(t * 1.5f) * 0.8f * u
    }
    // Its eyes are open in these moods, so its head follows where it looks.
    val looking = !sniffing && !happyShut && (mood == Mood.Happy || mood == Mood.Eating || mood == Mood.Sleepy)
    val headTilt = when {
        scratching -> -14f * p.scratch + sin(p.t * 30f) * 2f * p.scratch
        sniffing -> 0f
        mood == Mood.Happy -> sin(t * 0.7f) * 3f + look.x * 7f
        mood == Mood.Sleepy -> -4f
        else -> 0f
    }
    // A wary critter trembles slightly, like a growl you can see.
    val hx = cx + (if (mood == Mood.Wary) sin(t * 40f) * 0.35f * u else 0f) + (if (looking) look.x * 2.5f * u else 0f)
    // The morning stretch and a play bow lower its head and chest toward the ground.
    val hy = gy - 50f * u + headBob + stretch * 9f * u + (if (looking) look.y * 1.2f * u else 0f)

    // Tail (behind the body), wagging around its base. Up high in a play bow. A cat's swishes, up
    // behind it with a hook at the tip; a fox's is a big brush.
    val tailBase = Offset(cx + 15f * u, gy - 8f * u - stretch * 6f * u)
    when (k.tail) {
        TailKind.Wag -> rotate(sin(p.wag) * 22f - stretch * 20f, pivot = tailBase) {
            drawLine(FurDark, tailBase, tailBase + Offset(11f * u, -13f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
        }
        TailKind.Long -> rotate(sin(p.wag) * 8f - stretch * 10f, pivot = tailBase) {
            tailCurve(k, tailBase, tailBase + Offset(20f * u, -4f * u), tailBase + Offset(14f * u, -30f * u), u)
        }
        TailKind.Bushy -> rotate(sin(p.wag) * 14f - stretch * 15f, pivot = tailBase) {
            tailCurve(k, tailBase, tailBase + Offset(16f * u, -2f * u), tailBase + Offset(19f * u, -18f * u), u)
        }
    }

    // Haunches, body, belly. Scratching lifts the near haunch.
    oval(FurDark, cx - 15f * u, gy - 7f * u - p.scratch * 4f * u, 16f * u, 14f * u)
    oval(FurDark, cx + 15f * u, gy - 7f * u, 16f * u, 14f * u)
    val bodyH = 34f * u * (1f + breath * 0.025f) * (1f - stretch * 0.12f)
    oval(Fur, cx, gy - bodyH / 2f, k.width * u, bodyH)
    oval(Cream, cx, gy - 13f * u, 20f * u, 22f * u)

    // Front legs and paws. In privacy mode they're lifted to cover its eyes instead (drawn after the
    // head), and a batting paw is drawn raised, after the head.
    val reachOut = stretch * 5f * u
    val batting = p.pawUp > 0.01f
    if (mood != Mood.Private) {
        if (!batting) {
            drawRoundRect(Legs, Offset(cx - 11f * u - reachOut, gy - 18f * u), Size(7f * u, 16f * u), CornerRadius(3.5f * u))
            oval(k.paws, cx - 7.5f * u - reachOut, gy - 2.5f * u, 10f * u, 6f * u)
        }
        drawRoundRect(Legs, Offset(cx + 4f * u + reachOut, gy - 18f * u), Size(7f * u, 16f * u), CornerRadius(3.5f * u))
        oval(k.paws, cx + 7.5f * u + reachOut, gy - 2.5f * u, 10f * u, 6f * u)
    }

    // Collar and tag (a cat's is a little bell; a fox wears none)
    k.collar?.let { drawRoundRect(it, Offset(cx - 11f * u, gy - 31f * u), Size(22f * u, 4f * u), CornerRadius(2f * u)) }
    k.tag?.let {
        drawCircle(it, radius = 2.2f * u, center = Offset(cx, gy - 25f * u))
        if (k == Species.Cat) drawLine(Ink, Offset(cx - 1f * u, gy - 24.6f * u), Offset(cx + 1f * u, gy - 24.6f * u), 0.5f * u, alpha = 0.6f)
    }

    // Food bowl while charging
    if (mood == Mood.Eating) {
        oval(Bowl, cx + 25f * u, gy - 3f * u, 18f * u, 7f * u)
        oval(Kibble, cx + 25f * u, gy - 5.5f * u, 13f * u, 3f * u)
    }

    // Scratching: the near hind leg comes up to the ear and goes at it.
    if (scratching) {
        val go = sin(p.t * 34f)
        val knee = Offset(cx - 25f * u, gy - 14f * u - p.scratch * 6f * u)
        val paw = Offset(hx - 19f * u + go * 1.2f * u, hy + 3f * u + go * 2.5f * u)
        val hip = Offset(cx - 15f * u, gy - 8f * u)
        val kn = Offset(hip.x + (knee.x - hip.x) * p.scratch, hip.y + (knee.y - hip.y) * p.scratch)
        val pw = Offset(hip.x + (paw.x - hip.x) * p.scratch, hip.y + (paw.y - hip.y) * p.scratch)
        val leg = k.legs ?: FurDark
        drawLine(leg, hip, kn, strokeWidth = 8f * u, cap = StrokeCap.Round)
        drawLine(leg, kn, pw, strokeWidth = 6f * u, cap = StrokeCap.Round)
        oval(k.paws, pw.x, pw.y, 8f * u, 6f * u)
    }

    // Head, tilted as one piece
    rotate(headTilt, pivot = Offset(hx, hy)) {
        // Floppy ears hang from the top of the head and swing outward.
        val earFlap = when (mood) {
            Mood.Excited -> sin(t * 12f) * 10f
            Mood.Alert -> 30f // perked up and out
            Mood.Wary -> -20f // pinned back against the head
            Mood.Napping, Mood.Bedtime, Mood.Resting -> -12f
            Mood.Private -> -10f
            Mood.Sleepy -> -6f
            else -> sin(t * 2f) * 2f
        } + p.shake * 28f
        if (k.ears == EarKind.Floppy) {
            val leftPivot = Offset(hx - 15f * u, hy - 12f * u)
            rotate(25f + earFlap, pivot = leftPivot) {
                oval(k.ear, leftPivot.x, leftPivot.y + 11f * u, 11f * u, 24f * u)
            }
            val rightPivot = Offset(hx + 15f * u, hy - 12f * u)
            rotate(-25f - earFlap, pivot = rightPivot) {
                oval(k.ear, rightPivot.x, rightPivot.y + 11f * u, 11f * u, 24f * u)
            }
        } else {
            // Pointed ears stand up; they swivel out flat when wary and droop a little when sleepy.
            val swivel = when (mood) {
                Mood.Alert -> -6f
                Mood.Wary -> 40f
                Mood.Napping, Mood.Bedtime, Mood.Resting -> 16f
                Mood.Private -> 12f
                Mood.Sleepy -> 9f
                Mood.Excited -> sin(t * 12f) * 6f
                else -> sin(t * 2f) * 2f
            } + p.shake * 20f
            for (s in listOf(-1f, 1f)) {
                val inner = Offset(hx + s * 3f * u, hy - 18f * u)
                val outer = Offset(hx + s * 18.5f * u, hy - 8f * u)
                val tip = Offset(hx + s * 15f * u, hy - 12f * u - k.earHeight * u)
                rotate(s * swivel, pivot = lerp(inner, outer, 0.5f)) { pointedEar(k, inner, outer, tip) }
            }
        }

        drawCircle(Fur, radius = 20f * u, center = Offset(hx, hy))
        when (k) {
            Species.Dog -> {
                oval(FurDark, hx + 7.5f * u, hy - 3f * u, 12f * u, 11f * u)   // eye patch
                oval(Cream, hx, hy + 8f * u, 20f * u, 14f * u)                 // muzzle
            }
            Species.Cat -> {
                // Tabby stripes on the forehead, and two little whisker pads.
                for (x in listOf(-4f, 0f, 4f)) drawLine(FurDark, Offset(hx + x * u, hy - 18f * u), Offset(hx + x * 0.8f * u, hy - 11.5f * u), 1.6f * u, StrokeCap.Round)
                oval(Cream, hx - 3.3f * u, hy + 8.2f * u, 8f * u, 6.5f * u)
                oval(Cream, hx + 3.3f * u, hy + 8.2f * u, 8f * u, 6.5f * u)
                oval(Cream, hx, hy + 11.2f * u, 6f * u, 4f * u)
            }
            Species.Fox -> {
                // White cheeks that flare out, and a white muzzle.
                for (s in listOf(-1f, 1f)) triangle(Cream, Offset(hx + s * 6f * u, hy + 1f * u), Offset(hx + s * 23f * u, hy + 9f * u), Offset(hx + s * 5f * u, hy + 15f * u))
                oval(Cream, hx, hy + 8.5f * u, 18f * u, 13f * u)
            }
        }

        // Tongue: out when excited, flicking while eating (not a cat's)
        val tongueOut = k.pants && (mood == Mood.Excited || (mood == Mood.Eating && sin(t * 8f) > 0.3f))
        if (tongueOut) oval(Tongue, hx + 0.5f * u, hy + 12.5f * u, 5f * u, 7f * u)

        // Nose with a little shine; a cat's is a small pink triangle.
        if (k == Species.Cat) {
            triangle(k.nose, Offset(hx - 2.4f * u, hy + 4.4f * u), Offset(hx + 2.4f * u, hy + 4.4f * u), Offset(hx, hy + 6.6f * u))
        } else {
            val w = if (k == Species.Fox) 6.2f else 8f
            oval(k.nose, hx, hy + 3.8f * u, w * u, w * 0.69f * u)
            drawCircle(Color.White, radius = 0.9f * u, center = Offset(hx - 1.4f * u, hy + 3f * u), alpha = 0.6f)
        }
        whiskers(k, hx, hy + 8.5f * u, u)

        // A big yawn in the middle of the morning stretch.
        if (p.yawn) {
            oval(Ink, hx, hy + 11f * u, 7f * u, 6.5f * u)
            oval(Tongue, hx, hy + 12.6f * u, 4.5f * u, 2.8f * u)
        }

        // Mouth: the usual soft smile, or a tight frown when wary
        if (!p.yawn) drawPath(Path().apply {
            moveTo(hx, hy + 6.3f * u)
            lineTo(hx, hy + 9f * u)
            if (mood == Mood.Wary) {
                moveTo(hx - 5f * u, hy + 11.8f * u)
                quadraticBezierTo(hx, hy + 7.6f * u, hx + 5f * u, hy + 11.8f * u)
            } else {
                quadraticBezierTo(hx - 2.5f * u, hy + 12f * u, hx - 5f * u, hy + 9.5f * u)
                moveTo(hx, hy + 9f * u)
                quadraticBezierTo(hx + 2.5f * u, hy + 12f * u, hx + 5f * u, hy + 9.5f * u)
            }
        }, Ink, style = Stroke(width = 1f * u, cap = StrokeCap.Round))

        // Eyes
        val blinking = (t % 4.2f) < 0.14f
        val ey = hy - 3f * u
        for (ex in listOf(hx - 7.5f * u, hx + 7.5f * u)) {
            when {
                sleeping(mood) || p.yawn -> drawEyeArc(ex, ey, u, smiling = false)
                mood == Mood.Excited || happyShut -> drawEyeArc(ex, ey, u, smiling = true)
                mood == Mood.Wary -> oval(Ink, ex, ey + 0.3f * u, 5.8f * u, 3.2f * u) // narrowed
                mood == Mood.Alert -> { // wide open, no blinking
                    k.eyes?.let { drawCircle(it, radius = 3.9f * u, center = Offset(ex, ey)) }
                    drawCircle(Ink, radius = if (k.eyes != null) 2.7f * u else 3.6f * u, center = Offset(ex, ey))
                    drawCircle(Color.White, radius = 1.2f * u, center = Offset(ex + 1.1f * u, ey - 1.2f * u))
                }
                blinking -> drawLine(Ink, Offset(ex - 2.8f * u, ey), Offset(ex + 2.8f * u, ey), 1f * u, StrokeCap.Round)
                mood == Mood.Sleepy -> oval(Ink, ex, ey + 0.6f * u, 5.8f * u, 2.2f * u)
                else -> {
                    // The pupils follow where it's looking; soft lids come down when it's at rest.
                    val px = ex + look.x * 1.4f * u
                    val py = ey + look.y * 1f * u
                    val iris = k.eyes
                    if (iris != null) {
                        // A coloured eye with a slit pupil.
                        drawCircle(iris, radius = 3.3f * u, center = Offset(ex + look.x * 0.6f * u, ey + look.y * 0.4f * u))
                        oval(Ink, px, py, 1.7f * u, 5f * u)
                    } else {
                        drawCircle(Ink, radius = 2.9f * u, center = Offset(px, py))
                    }
                    // The shine moves down with the lid, so it stays visible.
                    drawCircle(Color.White, radius = 0.9f * u, center = Offset(px + 0.9f * u, py - 1f * u + look.lid * 2.2f * u))
                    if (look.lid > 0.02f) drawLid(ex, ey, u, look.lid, if (ex > hx && k == Species.Dog) FurDark else Fur)
                }
            }
        }

        // Lowered brows when wary
        if (mood == Mood.Wary) {
            drawLine(Ink, Offset(hx - 11f * u, ey - 6f * u), Offset(hx - 4.5f * u, ey - 3.6f * u), 1.4f * u, StrokeCap.Round)
            drawLine(Ink, Offset(hx + 11f * u, ey - 6f * u), Offset(hx + 4.5f * u, ey - 3.6f * u), 1.4f * u, StrokeCap.Round)
        }

        // Rosy cheeks when happy-excited
        if (mood == Mood.Excited) {
            drawCircle(Blush, radius = 2.8f * u, center = Offset(hx - 12f * u, hy + 6f * u), alpha = 0.45f)
            drawCircle(Blush, radius = 2.8f * u, center = Offset(hx + 12f * u, hy + 6f * u), alpha = 0.45f)
        }
    }

    // A paw up beside its head, batting at something: from resting on the ground, up to cocked by
    // its cheek, and out to the side at each hit (BAT_PAW_X, BAT_PAW_Y).
    if (batting && mood != Mood.Private) {
        val shoulder = Offset(cx - 9f * u, gy - 24f * u)
        val rest = Offset(cx - 7.5f * u, gy - 3f * u)
        val cocked = Offset(cx - 17f * u, gy - 36f * u)
        val hit = Offset(cx + BAT_PAW_X * u, gy + BAT_PAW_Y * u)
        val raised = Offset(cocked.x + (hit.x - cocked.x) * p.bat, cocked.y + (hit.y - cocked.y) * p.bat)
        val paw = Offset(rest.x + (raised.x - rest.x) * p.pawUp, rest.y + (raised.y - rest.y) * p.pawUp)
        drawLine(Legs, shoulder, paw, strokeWidth = 7f * u, cap = StrokeCap.Round)
        oval(k.paws, paw.x, paw.y, 10f * u, 8f * u)
        drawToes(paw, u)
    }

    // Privacy mode: front legs reach up and the paws cover its eyes.
    if (mood == Mood.Private) {
        val eyeY = hy - 2.5f * u
        for (side in listOf(-1f, 1f)) {
            val shoulder = Offset(cx + side * 9f * u, gy - 24f * u)
            val paw = Offset(hx + side * 7.5f * u, eyeY)
            drawLine(Legs, shoulder, paw, strokeWidth = 7f * u, cap = StrokeCap.Round)
            drawLine(FurDark, shoulder, paw, strokeWidth = 7f * u, cap = StrokeCap.Round, alpha = 0.25f)
            oval(k.paws, paw.x, paw.y, 11f * u, 8f * u)
            drawToes(paw, u)
        }
    }
}

private fun DrawScope.drawToes(paw: Offset, u: Float) {
    drawLine(Ink, Offset(paw.x - 1.8f * u, paw.y - 2.6f * u), Offset(paw.x - 1.8f * u, paw.y - 0.6f * u), 0.7f * u, StrokeCap.Round)
    drawLine(Ink, Offset(paw.x + 1.8f * u, paw.y - 2.6f * u), Offset(paw.x + 1.8f * u, paw.y - 0.6f * u), 0.7f * u, StrokeCap.Round)
}

/**
 * A soft eyelid, [amount] of the way down (0 open, 1 closed), in the fur colour around that eye.
 * Its edge arches very slightly and has no outline: a dark or down-curved edge reads as a frown.
 */
private fun DrawScope.drawLid(x: Float, y: Float, u: Float, amount: Float, fur: Color) {
    val r = 3.6f * u
    val edge = y - r + amount.coerceIn(0f, 1f) * 2f * r
    val arch = 0.5f * u
    val lid = Path().apply {
        moveTo(x - r, y - r)
        lineTo(x + r, y - r)
        lineTo(x + r, edge + arch)
        quadraticBezierTo(x, edge - arch, x - r, edge + arch)
        close()
    }
    clipRect(left = x - r, top = y - r, right = x + r, bottom = y + r) {
        drawPath(lid, fur)
    }
}

/**
 * The side view, for walking. It faces left; the caller mirrors it to face right. Four legs swing in
 * pairs with the stride (wider when running); the far legs are a shade darker. [DogPose.reach] swings
 * the near front paw forward to swat at something in front of its nose (SWAT_PAW_X, SWAT_PAW_Y).
 */
private fun DrawScope.drawDogSide(p: DogPose, mood: Mood) {
    val k = p.species
    val Fur = k.fur
    val FurDark = k.furDark
    val Cream = k.cream
    val u = min(size.width, size.height) / 100f
    val cx = size.width / 2f
    val gy = size.height * FEET_Y
    val breath = sin(p.breath)
    val stride = p.stride
    val bob = sin(stride * 2f) * (if (p.running) 1.4f else 0.8f) * u
    val swing = if (p.running) 38f else 24f
    // A leap: legs tucked forward and back instead of stepping.
    val leaping = p.lift > 0.5f

    fun leg(x: Float, phase: Float, color: Color, front: Boolean) {
        val hip = Offset(x, gy - 20f * u + bob)
        val angle = if (leaping) (if (front) 50f else -45f) else sin(stride + phase) * swing
        rotate(angle, pivot = hip) {
            drawRoundRect(color, Offset(hip.x - 3f * u, hip.y), Size(6f * u, 18f * u), CornerRadius(3f * u))
            oval(k.paws, hip.x - 1f * u, hip.y + 18f * u, 8f * u, 4.5f * u)
        }
    }

    // Tail at the back, wagging; held high and going hard when it's wagging on purpose. A cat's
    // curls up with a hook; a fox carries its brush out behind.
    val tailBase = Offset(cx + 20f * u, gy - 28f * u + bob)
    when (k.tail) {
        TailKind.Wag -> rotate(sin(p.wag) * 15f, pivot = tailBase) {
            drawLine(FurDark, tailBase, tailBase + Offset(10f * u, -11f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
        }
        TailKind.Long -> rotate(sin(p.wag) * 8f, pivot = tailBase) {
            tailCurve(k, tailBase, tailBase + Offset(17f * u, -1f * u), tailBase + Offset(17f * u, -20f * u), u)
        }
        // Held low and out behind, so it doesn't read as more body; level when running.
        TailKind.Bushy -> rotate(sin(p.wag) * 8f + (if (p.running) -18f else 0f), pivot = tailBase) {
            tailCurve(k, tailBase + Offset(-2f * u, -2f * u), tailBase + Offset(10f * u, 4f * u), tailBase + Offset(17f * u, 17f * u), u)
        }
    }

    // Far legs, then the body, then the near legs. Diagonal pairs move together, like a trot.
    val nearLeg = k.legs ?: Fur
    val farLeg = k.legs ?: FurDark
    leg(cx - 12f * u, PI_F, farLeg, front = true)
    leg(cx + 15f * u, 0f, farLeg, front = false)
    val bodyLength = if (p.running) 49f else 46f
    val bodyHeight = 22f * (k.width / 38f)
    oval(Fur, cx, gy - 26f * u + bob, bodyLength * u, bodyHeight * u * (1f + breath * 0.02f))
    oval(Cream, cx - 2f * u, gy - 20f * u + bob, 28f * u, 9f * u * (k.width / 38f))
    if (k.stripes) {
        for (x in listOf(-4f, 3f, 10f)) {
            drawLine(FurDark, Offset(cx + x * u, gy - 26f * u - bodyHeight * 0.48f * u + bob), Offset(cx + (x + 1.5f) * u, gy - 26f * u - bodyHeight * 0.16f * u + bob), 1.6f * u, StrokeCap.Round)
        }
    }
    if (p.reach <= 0.01f) leg(cx - 15f * u, 0f, nearLeg, front = true)
    leg(cx + 12f * u, PI_F, nearLeg, front = false)

    // Head, out front. Sniffing lowers it toward the ground and bobs it.
    val sniffDrop = if (p.sniffing) 8f * u + sin(p.t * 9f) * 1.2f * u else 0f
    val hx = cx - 23f * u - (if (p.sniffing) 2f * u else 0f)
    val hy = gy - 40f * u + bob + sniffDrop
    k.collar?.let { drawRoundRect(it, Offset(hx + 6f * u, hy + 5f * u - sniffDrop * 0.5f), Size(5f * u, 13f * u), CornerRadius(2.5f * u)) }
    // Pointed ears stand up behind the eye, swept back when running; drawn before the head.
    if (k.ears == EarKind.Pointed) {
        val inner = Offset(hx - 2f * u, hy - 12f * u)
        val outer = Offset(hx + 9f * u, hy - 8f * u)
        val tip = Offset(hx + 5f * u, hy - 11f * u - k.earHeight * 0.85f * u)
        rotate((if (p.running) 28f else 0f) + sin(stride * 2f) * 3f, pivot = lerp(inner, outer, 0.5f)) { pointedEar(k, inner, outer, tip) }
    }
    drawCircle(Fur, radius = (if (k == Species.Cat) 13f else 14f) * u, center = Offset(hx, hy))
    when (k) {
        Species.Dog -> {
            oval(Cream, hx - 11f * u, hy + 4f * u, 15f * u, 9.5f * u)              // snout
            oval(Ink, hx - 18f * u, hy + 1.8f * u, 4.6f * u, 3.6f * u)            // nose
            drawLine(Ink, Offset(hx - 15f * u, hy + 7.5f * u), Offset(hx - 9f * u, hy + 7f * u), 0.9f * u, StrokeCap.Round)
        }
        Species.Cat -> {
            for (x in listOf(-3f, 1f)) drawLine(FurDark, Offset(hx + x * u, hy - 12.5f * u), Offset(hx + (x + 1f) * u, hy - 7f * u), 1.5f * u, StrokeCap.Round)
            oval(Cream, hx - 9.5f * u, hy + 4.5f * u, 9.5f * u, 7f * u)           // short snout
            oval(k.nose, hx - 13.6f * u, hy + 1.9f * u, 3.2f * u, 2.4f * u)       // pink nose
            drawLine(Ink, Offset(hx - 13f * u, hy + 6.8f * u), Offset(hx - 9.5f * u, hy + 6.6f * u), 0.8f * u, StrokeCap.Round)
            whiskers(k, hx - 9f * u, hy + 4.5f * u, u, listOf(-1f))
        }
        Species.Fox -> {
            oval(Cream, hx - 3f * u, hy + 6f * u, 14f * u, 9f * u)               // white cheek
            oval(Cream, hx - 12.5f * u, hy + 5.2f * u, 17f * u, 7f * u)           // long snout
            oval(k.nose, hx - 21f * u, hy + 2.8f * u, 3.8f * u, 3f * u)           // nose
            drawLine(Ink, Offset(hx - 19f * u, hy + 7.2f * u), Offset(hx - 11f * u, hy + 7.4f * u), 0.8f * u, StrokeCap.Round)
            whiskers(k, hx - 15f * u, hy + 4.5f * u, u, listOf(-1f))
        }
    }
    if (k.pants && (mood == Mood.Excited || p.running)) oval(Tongue, hx - 11f * u, hy + 9.5f * u, 3.5f * u, 4.5f * u)
    // Eye: open and bright, or narrow when sleepy
    val ex = hx - 6f * u
    val ey = hy - 3.5f * u
    if (mood == Mood.Sleepy) {
        oval(Ink, ex, ey + 0.5f * u, 4.6f * u, 1.8f * u)
    } else if (k.eyes != null) {
        drawCircle(k.eyes, radius = 2.7f * u, center = Offset(ex, ey))
        oval(Ink, ex - 0.3f * u, ey, 1.3f * u, 4.2f * u)
        drawCircle(Color.White, radius = 0.6f * u, center = Offset(ex - 0.9f * u, ey - 1f * u))
    } else {
        drawCircle(Ink, radius = 2.5f * u, center = Offset(ex, ey))
        drawCircle(Color.White, radius = 0.8f * u, center = Offset(ex - 0.6f * u, ey - 0.9f * u))
    }
    // A dog's ear hangs at the back of the head and bounces with each step; streams back when running.
    if (k.ears == EarKind.Floppy) {
        val earPivot = Offset(hx + 4f * u, hy - 10f * u)
        rotate((if (p.running) -45f else -15f) + sin(stride * 2f) * 6f, pivot = earPivot) {
            oval(k.ear, earPivot.x + 1f * u, earPivot.y + 10f * u, 10f * u, 22f * u)
        }
    }

    // The near front paw swiping forward, drawn last so it's in front of its chin.
    if (p.reach > 0.01f) {
        val r = p.reach.coerceIn(0f, 1f)
        val hip = Offset(cx - 15f * u + (-2f * u) * r, gy - 20f * u + bob + (-4f * u) * r)
        val length = (18f + 8f * r) * u
        val a = r * 100f * PI_F / 180f
        val paw = Offset(hip.x - sin(a) * length, hip.y + cos(a) * length)
        drawLine(nearLeg, hip, paw, strokeWidth = 6.5f * u, cap = StrokeCap.Round)
        oval(k.paws, paw.x, paw.y, 8.5f * u, 6f * u)
    }
}

/**
 * Seen from straight above, head toward the top of the square, turned to [DogPose.heading]. Walking or
 * running, its legs step out at the sides; [DogPose.curled] draws it curled up asleep.
 */
private fun DrawScope.drawDogAbove(p: DogPose) {
    val k = p.species
    val Fur = k.fur
    val FurDark = k.furDark
    val Cream = k.cream
    val u = min(size.width, size.height) / 100f
    val cx = size.width / 2f
    val cy = size.height / 2f
    val breath = sin(p.breath)
    rotate(p.heading, pivot = Offset(cx, cy)) {
        if (p.curled) {
            drawCurledAbove(p, u, cx, cy, breath)
        } else {
            val run = if (p.running) 1f else 0f
            val sway = sin(p.stride) * (2f + 2f * run)
            // Shadow, a little behind and to the side, as if lit from the top left.
            oval(Color.Black, cx + 3f * u, cy + 5f * u, 30f * u, (64f + 6f * run) * u, alpha = 0.14f)
            rotate(sway, pivot = Offset(cx, cy + 4f * u)) {
                // Legs from under the body, paws out at the sides: walking in diagonal pairs,
                // running in a gallop (front pair reaching forward as the back pair pushes off).
                val amp = (4f + 6f * run) * u
                fun leg(sideX: Float, rootY: Float, phase: Float, color: Color) {
                    val swing = sin(p.stride + phase)
                    val root = Offset(cx + sideX * 8f * u, rootY)
                    val paw = Offset(cx + sideX * (14f + 1.5f * abs(swing)) * u, rootY - swing * amp)
                    drawLine(color, root, paw, strokeWidth = 6f * u, cap = StrokeCap.Round)
                    drawCircle(k.paws, radius = 3.2f * u, center = paw)
                }
                val gallop = run > 0.5f
                leg(-1f, cy - 9f * u, 0f, k.legs ?: Fur)
                leg(1f, cy - 9f * u, if (gallop) 0.5f else PI_F, k.legs ?: Fur)
                leg(-1f, cy + 17f * u, if (gallop) PI_F else PI_F, k.legs ?: FurDark)
                leg(1f, cy + 17f * u, if (gallop) PI_F + 0.5f else 0f, k.legs ?: FurDark)

                // Tail at the back, wagging side to side (a cat's longer and curving, a fox's a brush).
                val tailBase = Offset(cx, cy + 25f * u)
                when (k.tail) {
                    TailKind.Wag -> rotate(sin(p.wag) * 28f, pivot = tailBase) {
                        drawLine(FurDark, tailBase, tailBase + Offset(0f, 13f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
                    }
                    TailKind.Long -> rotate(sin(p.wag) * 22f, pivot = tailBase) {
                        tailCurve(k, tailBase, tailBase + Offset(4f * u, 12f * u), tailBase + Offset(-3f * u, 22f * u), u)
                    }
                    TailKind.Bushy -> rotate(sin(p.wag) * 16f, pivot = tailBase) {
                        tailCurve(k, tailBase, tailBase + Offset(0f, 9f * u), tailBase + Offset(0f, 19f * u), u)
                    }
                }

                // Body, with a darker saddle along its back (a cat's tabby stripes across it).
                val long = (46f + 4f * run) * u
                oval(Fur, cx, cy + 4f * u, 29f * (k.width / 38f) * u * (1f + breath * 0.02f), long)
                if (k.stripes) {
                    for (y in listOf(-6f, 2f, 10f, 18f)) drawLine(FurDark, Offset(cx - 7f * u, cy + y * u), Offset(cx + 7f * u, cy + (y + 1.5f) * u), 2f * u, StrokeCap.Round)
                } else {
                    oval(FurDark, cx, cy + 9f * u, 15f * u, 22f * u, alpha = 0.55f)
                }
                // Collar
                k.collar?.let { drawRoundRect(it, Offset(cx - 10f * u, cy - 17.5f * u), Size(20f * u, 4f * u), CornerRadius(2f * u)) }

                // Head, nose first. Sniffing: it goes down and forward, and noses about.
                val sniff = if (p.sniffing) 1f else 0f
                val hx = cx + sniff * sin(p.t * 2.2f) * 3f * u
                val hy = cy - 25f * u - sniff * (2f + sin(p.t * 9f)) * u
                // Ears hang off the sides of the head, swept back when running.
                if (k.ears == EarKind.Floppy) {
                    val earSweep = 18f + 22f * run + sin(p.stride * 2f) * 4f * run
                    rotate(earSweep, pivot = Offset(hx - 9f * u, hy - 2f * u)) {
                        oval(k.ear, hx - 11f * u, hy + 5f * u, 8f * u, 16f * u)
                    }
                    rotate(-earSweep, pivot = Offset(hx + 9f * u, hy - 2f * u)) {
                        oval(k.ear, hx + 11f * u, hy + 5f * u, 8f * u, 16f * u)
                    }
                }
                drawCircle(Fur, radius = 12.5f * u, center = Offset(hx, hy))
                // Pointed ears, seen from above: they stick up and out at the back of the head.
                if (k.ears == EarKind.Pointed) {
                    val back = 3f * run
                    for (s in listOf(-1f, 1f)) {
                        pointedEar(k, Offset(hx + s * 3f * u, hy + 1f * u), Offset(hx + s * 11.5f * u, hy - 3f * u), Offset(hx + s * (14f + back) * u, hy + (7f + back * 2f) * u))
                    }
                }
                when (k) {
                    Species.Dog -> {
                        oval(Cream, hx, hy - 10f * u, 10f * u, 11f * u)            // snout
                        oval(Ink, hx, hy - 15.5f * u, 5.2f * u, 3.6f * u)          // nose
                    }
                    Species.Cat -> {
                        oval(Cream, hx, hy - 9.5f * u, 9f * u, 7f * u)
                        oval(k.nose, hx, hy - 12.5f * u, 3.2f * u, 2.4f * u)
                        whiskers(k, hx, hy - 9.5f * u, u)
                    }
                    Species.Fox -> {
                        oval(Cream, hx, hy - 11.5f * u, 8.5f * u, 14f * u)
                        oval(k.nose, hx, hy - 18.5f * u, 4.2f * u, 3f * u)
                    }
                }
                // Eyes, just showing over the snout.
                for (s in listOf(-1f, 1f)) {
                    drawCircle(Ink, radius = 1.7f * u, center = Offset(hx + s * 5.2f * u, hy - 4.5f * u))
                    drawCircle(Color.White, radius = 0.5f * u, center = Offset(hx + s * 5.2f * u + 0.5f * u, hy - 5f * u))
                }
            }
        }
    }
}

/** Curled up asleep, seen from above: a round body, its head tucked into its tail. */
private fun DrawScope.drawCurledAbove(p: DogPose, u: Float, cx: Float, cy: Float, breath: Float) {
    val k = p.species
    val Fur = k.fur
    val FurDark = k.furDark
    val Cream = k.cream
    val swell = 1f + breath * 0.025f
    oval(Color.Black, cx + 3f * u, cy + 4f * u, 54f * u, 52f * u, alpha = 0.14f)
    scale(scaleX = swell, scaleY = swell, pivot = Offset(cx, cy)) {
        // Back and haunch: one round shape, with the saddle curving round it.
        drawCircle(Fur, radius = 24f * u, center = Offset(cx, cy))
        drawPath(Path().apply {
            moveTo(cx + 14f * u, cy - 15f * u)
            quadraticBezierTo(cx + 27f * u, cy + 4f * u, cx + 8f * u, cy + 20f * u)
        }, FurDark, alpha = 0.55f, style = Stroke(width = 10f * u, cap = StrokeCap.Round))
        // Tail wrapped round the front, its tip by the nose. (A fox's brush goes over its nose, below.)
        if (k.tail != TailKind.Bushy) drawPath(Path().apply {
            moveTo(cx + 12f * u, cy + 19f * u)
            quadraticBezierTo(cx - 6f * u, cy + 30f * u, cx - 20f * u, cy + 13f * u)
        }, FurDark, style = Stroke(width = (if (k == Species.Cat) 4.5f else 6f) * u, cap = StrokeCap.Round))
        // Front paws tucked in under the chin.
        oval(k.paws, cx - 6f * u, cy + 12f * u, 7f * u, 5f * u)
        oval(k.paws, cx + 1f * u, cy + 13f * u, 7f * u, 5f * u)
        // Head resting on the tail, nose pointing round the curl.
        val hx = cx - 9f * u
        val hy = cy + 4f * u
        if (k.ears == EarKind.Floppy) {
            rotate(-30f, pivot = Offset(hx - 6f * u, hy - 9f * u)) {
                oval(k.ear, hx - 6f * u, hy - 9f * u, 9f * u, 15f * u)
            }
        } else {
            pointedEar(k, Offset(hx - 9f * u, hy - 5f * u), Offset(hx - 1f * u, hy - 10f * u), Offset(hx - 9f * u, hy - 17f * u))
            pointedEar(k, Offset(hx + 1f * u, hy - 10f * u), Offset(hx + 8f * u, hy - 6f * u), Offset(hx + 7f * u, hy - 17f * u))
        }
        drawCircle(Fur, radius = 11.5f * u, center = Offset(hx, hy))
        oval(Cream, hx - 3f * u, hy + 8.5f * u, 10f * u, 8f * u)
        oval(k.nose, hx - 4.5f * u, hy + 12f * u, 4.2f * u, 3f * u)
        // A fox tucks its nose into its brush.
        if (k.tail == TailKind.Bushy) {
            tailCurve(k, Offset(cx + 12f * u, cy + 19f * u), Offset(cx - 2f * u, cy + 30f * u), Offset(cx - 14f * u, cy + 17f * u), u)
        }
        drawEyeArc(hx - 5f * u, hy + 1f * u, u * 0.8f, smiling = false)
        drawEyeArc(hx + 4f * u, hy + 2f * u, u * 0.8f, smiling = false)
    }
}

private const val PI_F = PI.toFloat()

/** Closed eyes: a happy "^" curve, or a sleepy downward curve. */
private fun DrawScope.drawEyeArc(x: Float, y: Float, u: Float, smiling: Boolean) {
    val bend = if (smiling) -2.5f * u else 2f * u
    val path = Path().apply {
        moveTo(x - 2.8f * u, y)
        quadraticBezierTo(x, y + bend, x + 2.8f * u, y)
    }
    drawPath(path, Ink, style = Stroke(width = 1f * u, cap = StrokeCap.Round))
}
