package com.critter.prototype

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

// The critter's face: the critter wearing no avatar. Pure Kotlin, no Android code, so the logic
// tests can check it and devcheck can draw every style in every state as pictures.
//
// How it works: a handful of numbers (how open the eyes are, where they look, the mouth's curve,
// how much it's talking, listening or thinking...) ease toward the targets of the current state.
// Each style turns those numbers into simple marks (shapes, dots, glows) on a 200 x 200 square.
// FaceView.kt draws the marks. Ported from the Faces in motion board on the face concepts canvas.

/** The two ways it shows itself (decided Nov 12, 2026). */
enum class CritterLook(val id: String, val label: String) {
    /** The default: it's the phone, and its face appears to talk with you. Later it roams in a body. */
    Main("main", "Main look"),

    /** The classic pet: ground at the bottom, the critter in its play area. Still a face to talk. */
    PlayArea("play", "Play area");

    companion object {
        fun byId(id: String?): CritterLook = entries.firstOrNull { it.id == id } ?: Main
    }
}

/** The nine face styles. [ground] is the colour the face sits on; [darkGround] says whether text on it is light. */
enum class FaceStyle(val id: String, val label: String, val ground: Long, val darkGround: Boolean, val blurb: String) {
    Dots("dots", "Dots", 0xFFFFFFFF, false, "Two dots and a line. The plainest face."),
    Lantern("lantern", "Lantern", 0xFF101522, true, "Made of light. Glows brighter as it listens."),
    Glass("glass", "Glass", 0xFF2458C7, true, "App icons for eyes, the ask bar for a mouth."),
    Waveform("wave", "Waveform", 0xFF1F2430, true, "Its mouth is a voice line: white hearing you, blue talking."),
    Ripple("ripple", "Ripple", 0xFF0E3B43, true, "Rings spread from its eyes while it hears you."),
    Pixel("pixel", "Pixel", 0xFFC9D6B8, false, "Chunky squares, like a 90s pocket pet."),
    Ink("ink", "Ink", 0xFFE6ECF2, false, "Brush strokes that never sit quite still."),
    Shadow("shadow", "Shadow", 0xFF0A0A0C, true, "Eyes in the dark. A mouth only when it speaks."),
    PaperCut("paper", "Paper cut", 0xFFF4B860, false, "Cut-out paper layers. Lids slide over its pupils.");

    companion object {
        fun byId(id: String?): FaceStyle = entries.firstOrNull { it.id == id } ?: Dots
    }
}

/** What the face is doing. [Away] means it isn't showing. */
enum class FaceState(val spoken: String) {
    Away("away"),
    Attention("paying attention"),
    Listening("listening"),
    Thinking("thinking"),
    Talking("talking"),
    Happy("happy"),
    Rest("resting"),
    Wary("wary"),
    Huh("didn't understand"),
    Asleep("asleep"),
    Private("in privacy mode, not looking or listening"),
    Charging("charging"),
    LowBattery("low on battery"),
}

/** What a reply's wording says about how the face should look once it's said. */
fun faceForReply(say: String): FaceState {
    val s = say.trim().lowercase()
    val unsure = listOf("i didn't", "i couldn't", "i can't", "hmm", "sorry", "i don't", "i'm not sure", "huh")
    // How each personality starts a line when it has done what was asked (Personality.kt).
    val pleased = listOf("got it", "okay, i've", "okay.", "done", "noted", "i'll remember")
    return when {
        unsure.any { s.startsWith(it) } -> FaceState.Huh
        pleased.any { s.startsWith(it) } -> FaceState.Happy
        else -> FaceState.Attention
    }
}

/** How long a typed reply's mouth moves, in milliseconds: a moment per letter, capped. */
fun silentTalkMillis(say: String): Long = (400L + 45L * say.length).coerceAtMost(3_000L)

// ---- the numbers, and where each state wants them ----

private class Target(
    val show: Float = 1f, val open: Float = 0.5f, val wary: Float = 0f, val happy: Float = 0f,
    val gx: Float = 0f, val gy: Float = 0.5f, val smile: Float = 0.2f, val talk: Float = 0f,
    val listen: Float = 0f, val think: Float = 0f, val huh: Float = 0f, val glow: Float = 0.45f,
    val sleep: Float = 0f, val shut: Float = 0f,
)

private fun targetFor(state: FaceState): Target = when (state) {
    FaceState.Away -> Target(show = 0f, open = 0.8f, gy = 0f)
    FaceState.Rest -> Target()
    FaceState.Attention -> Target(open = 1f, gy = 0f, smile = 0.35f, glow = 0.8f)
    FaceState.Listening -> Target(open = 1f, gy = -0.1f, smile = 0.15f, listen = 1f, glow = 1f)
    FaceState.Thinking -> Target(open = 0.78f, gx = 0.7f, gy = -0.8f, smile = 0f, think = 1f, glow = 0.7f)
    FaceState.Talking -> Target(open = 0.92f, gy = 0.1f, smile = 0.3f, talk = 1f, glow = 0.85f)
    FaceState.Happy -> Target(open = 1f, gy = 0f, smile = 0.9f, happy = 1f, glow = 0.9f)
    FaceState.Wary -> Target(open = 0.8f, gy = 0f, smile = -0.2f, wary = 1f, glow = 0.8f)
    FaceState.Huh -> Target(open = 1f, gy = -0.1f, gx = -0.2f, smile = 0f, huh = 1f, glow = 0.8f)
    FaceState.Asleep -> Target(open = 0f, gy = 0.3f, smile = 0.1f, glow = 0.15f, sleep = 1f)
    FaceState.Private -> Target(open = 0f, gy = 0f, smile = 0f, glow = 0.2f, shut = 1f)
    FaceState.Charging -> Target(open = 0.65f, gy = 0.3f, smile = 0.55f, glow = 0.95f)
    FaceState.LowBattery -> Target(open = 0.3f, gy = 0.55f, smile = 0f, glow = 0.25f)
}

/** The face's numbers right now. One per face on screen. */
class FacePose {
    var time = 0f
    var show = 0f
    var open = 0.8f
    var wary = 0f
    var happy = 0f
    var gx = 0f
    var gy = 0f
    var smile = 0.2f
    var talk = 0f
    var listen = 0f
    var think = 0f
    var huh = 0f
    var glow = 0.45f
    var sleep = 0f

    /** Privacy mode: eyes shut flat, unlike sleep's curved ones. */
    var shut = 0f

    /** Its personality: how fast it moves (1 is the designed pace) and how much its mouth curves up. */
    var tempo = 1f
    var cheer = 1f

    /** Moves [dt] seconds toward [state]. Eyes open and close fast; looking around is gentler. */
    fun step(state: FaceState, seconds: Float) {
        val dt = seconds * tempo
        time += dt
        val tg = targetFor(state)
        var gxTarget = tg.gx
        var gyTarget = tg.gy
        when (state) {
            FaceState.Rest, FaceState.Asleep, FaceState.Charging, FaceState.LowBattery -> gxTarget = 0.55f * sin(time * 0.35f)
            FaceState.Talking -> gyTarget = if (sin(time * 0.9f) > 0.35f) 0.75f else 0.05f // glances at what it's saying
            FaceState.Thinking -> gxTarget = 0.7f + 0.15f * sin(time * 1.7f)
            else -> Unit
        }
        fun ease(v: Float, to: Float, rate: Float) = v + (to - v) * (1f - exp(-dt * rate))
        show = ease(show, tg.show, 7f)
        open = ease(open, tg.open, 14f)
        wary = ease(wary, tg.wary, 9f)
        happy = ease(happy, tg.happy, 9f)
        gx = ease(gx, gxTarget, 6f)
        gy = ease(gy, gyTarget, 6f)
        smile = ease(smile, if (tg.smile > 0f) min(1f, tg.smile * cheer) else tg.smile, 9f)
        talk = ease(talk, tg.talk, 9f)
        listen = ease(listen, tg.listen, 9f)
        think = ease(think, tg.think, 9f)
        huh = ease(huh, tg.huh, 9f)
        glow = ease(glow, tg.glow, 9f)
        sleep = ease(sleep, tg.sleep, 9f)
        shut = ease(shut, tg.shut, 9f)
    }

    /** Jumps straight to [state], for previews and tests. */
    fun settle(state: FaceState) {
        repeat(80) { step(state, 0.04f) }
    }

    /** How big the face is drawn: it grows in as it arrives, and breathes while asleep. */
    val scale: Float get() = (0.72f + 0.28f * show) * (1f + 0.025f * sleep * sin(time * 1.6f))

    /** How see-through the whole face is. */
    val alpha: Float get() = (show * 1.15f - 0.1f).coerceIn(0f, 1f)

    /** True when nothing on the face moves much, so it can be drawn less often to save battery. */
    val calm: Boolean get() = show < 0.02f || (sleep > 0.5f) || (open < 0.08f && talk < 0.02f && listen < 0.02f)
}

// ---- the marks a face is made of, on a 200 x 200 square ----

data class Pt(val x: Float, val y: Float)

sealed class Mark {
    /** Lines or filled shapes. Each contour is one run of points. */
    class Shape(
        val contours: List<List<Pt>>,
        val closed: Boolean,
        val fill: Long? = null,
        val stroke: Long? = null,
        val width: Float = 0f,
        val alpha: Float = 1f,
        val dx: Float = 0f,
        val dy: Float = 0f,
    ) : Mark()

    /** A circle, optionally kept inside [clip] (the paper-cut pupils stay inside their eyes). */
    class Dot(
        val x: Float, val y: Float, val r: Float,
        val fill: Long? = null, val stroke: Long? = null, val width: Float = 0f, val alpha: Float = 1f,
        val clip: List<Pt>? = null,
    ) : Mark()

    /** A soft glow, brightest in the middle. */
    class Glow(val x: Float, val y: Float, val r: Float, val color: Long, val alpha: Float) : Mark()
}

/** The marks for [style] with the numbers in [p]. */
fun faceMarks(style: FaceStyle, p: FacePose): List<Mark> = FaceDrawing(p).marks(style)

private class FaceDrawing(val p: FacePose) {
    val t = p.time

    fun marks(style: FaceStyle): List<Mark> = when (style) {
        FaceStyle.Dots -> dots()
        FaceStyle.Lantern -> lantern()
        FaceStyle.Glass -> glass()
        FaceStyle.Waveform -> wave()
        FaceStyle.Ripple -> ripple()
        FaceStyle.Pixel -> pixel()
        FaceStyle.Ink -> ink()
        FaceStyle.Shadow -> shadow()
        FaceStyle.PaperCut -> paper()
    }

    // ---- shared helpers ----

    fun mix(a: Long, b: Long, u: Float): Long {
        val k = u.coerceIn(0f, 1f)
        fun ch(c: Long, s: Int) = ((c shr s) and 0xFF).toInt()
        fun m(s: Int) = (ch(a, s) + (ch(b, s) - ch(a, s)) * k).roundToInt().toLong()
        return (0xFFL shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    /** A repeatable wobble in -1..1, the same for the same point and frame: hand-drawn "boil". */
    fun jitter(i: Float, seed: Int): Float {
        val v = sin(i * 12.9898f + seed * 78.233f) * 43758.5453f
        return (v - floor(v) - 0.5f) * 2f
    }

    fun blink(phase: Float): Float {
        if (p.sleep > 0.5f || p.happy > 0.5f || p.show < 0.5f || p.open < 0.2f) return 1f
        val u = ((t + phase) % 4.3f) / 0.17f
        return if (u < 1f) 1f - sin(PI.toFloat() * u) * 0.92f else 1f
    }

    fun talkOpen(time: Float = t): Float {
        if (p.talk < 0.02f) return 0f
        val syll = abs(sin(time * 10.5f)) * (0.65f + 0.35f * sin(time * 3.1f))
        val pause = if (sin(time * 2.2f) > -0.65f) 1f else 0.12f
        return p.talk * max(0f, syll) * pause
    }

    class EyeOpts(
        val blink: Float = 1f, val squircle: Boolean = false, val lens: Boolean = false,
        val minGap: Float = 3.5f, val wobble: Float = 0f, val seed: Int = 0,
    )

    /** One eye's outline. [side] is -1 for the left eye, 1 for the right. */
    fun eye(cx0: Float, cy0: Float, rx0: Float, ry0: Float, side: Int, o: EyeOpts = EyeOpts()): List<Pt> {
        val s = if (side < 0) 1f + 0.18f * p.huh else 1f - 0.16f * p.huh
        val cy = cy0 - (if (side > 0) 6f * p.huh else 0f) + p.gy * 5f
        val cx = cx0 + p.gx * 7f
        val rx = rx0 * s
        val ry = ry0 * s
        val c = 1f - (p.open * o.blink).coerceIn(0f, 1f)
        val happyLift = 1f - 1.75f * p.happy
        val bottomMid = cy + ry * (1f - 0.6f * c) * happyLift
        // The top lowers as a soft dome rather than a flat lid, so rest reads calm, not bored.
        var top = 1f - 1.15f * c
        if (p.happy < 0.5f) top = max(top, (cy - bottomMid + o.minGap) / ry)
        val pts = ArrayList<Pt>(36)
        for (i in 0 until 36) {
            val th = 2f * PI.toFloat() * i / 36f
            var cs = cos(th)
            var sn = sin(th)
            if (o.squircle) {
                cs = sign(cs) * abs(cs).pow(0.45f)
                sn = sign(sn) * abs(sn).pow(0.45f)
            }
            if (o.lens) sn *= abs(sn)
            var x = cx + rx * cs
            var y = cy + ry * sn
            if (o.wobble > 0f) {
                x += jitter(i.toFloat(), o.seed) * o.wobble
                y += jitter(i + 50f, o.seed) * o.wobble
            }
            y = if (sn > 0f) cy + (y - cy) * (1f - 0.6f * c) * happyLift else cy + (y - cy) * top
            if (p.shut > 0.01f) {
                // Shut flat: a straight bar, the same on every style, so privacy mode reads at a glance.
                val bar = cy + ry * 0.3f + (if (sn > 0f) 1f else -1f) * o.minGap / 2f
                y += (bar - y) * p.shut
            }
            if (p.wary > 0.01f) {
                val u = if (side < 0) (x - (cx - rx)) / (2f * rx) else (cx + rx - x) / (2f * rx)
                val lid = min(cy - ry * top + p.wary * ry * 1.15f * u, bottomMid - o.minGap)
                if (y < lid) y = lid
            }
            pts += Pt(x, y)
        }
        return pts
    }

    fun quad(a: Pt, c: Pt, b: Pt, out: MutableList<Pt>, n: Int = 14) {
        for (i in 1..n) {
            val u = i / n.toFloat()
            val v = 1f - u
            out += Pt(v * v * a.x + 2 * v * u * c.x + u * u * b.x, v * v * a.y + 2 * v * u * c.y + u * u * b.y)
        }
    }

    fun cubic(a: Pt, c1: Pt, c2: Pt, b: Pt, out: MutableList<Pt>, n: Int = 16) {
        for (i in 1..n) {
            val u = i / n.toFloat()
            val v = 1f - u
            out += Pt(
                v * v * v * a.x + 3 * v * v * u * c1.x + 3 * v * u * u * c2.x + u * u * u * b.x,
                v * v * v * a.y + 3 * v * v * u * c1.y + 3 * v * u * u * c2.y + u * u * u * b.y,
            )
        }
    }

    /** A mouth: a curved line when closed, rounding into a bowl as it opens. */
    fun mouth(cx0: Float, cy0: Float, w: Float, open: Float, openH: Float = w * 0.42f, wobble: Float = 0f, seed: Int = 0): List<Pt> {
        val cx = cx0 + p.gx * 3f + p.think * 5f
        val cy = cy0 + p.gy * 3f
        val ww = w * (1f - 0.32f * open) * (1f - 0.25f * p.wary) * (1f - 0.3f * p.think)
        val k = p.smile * w * 0.2f
        val tilt = p.huh * 6f
        val x0 = cx - ww / 2f
        val x1 = cx + ww / 2f
        val y0 = cy + tilt
        val y1 = cy - tilt
        val up = cy + 2f * k - open * openH * 0.35f
        val qy = cy + 2f * k
        val a = min(1f, open * 1.6f)
        val lo = qy + open * openH * 1.5f
        val c1 = Pt(x1 + (cx - x1) * 2f / 3f * (1f - a), (y1 + (qy - y1) * 2f / 3f) * (1f - a) + lo * a)
        val c2 = Pt(x0 + (cx - x0) * 2f / 3f * (1f - a), (y0 + (qy - y0) * 2f / 3f) * (1f - a) + lo * a)
        fun j(pt: Pt, i: Int) = if (wobble > 0f) Pt(pt.x + jitter(i.toFloat(), seed) * wobble, pt.y + jitter(i + 7f, seed) * wobble) else pt
        val start = j(Pt(x0, y0), 1)
        val out = mutableListOf(start)
        quad(start, j(Pt(cx, up), 2), j(Pt(x1, y1), 3), out)
        cubic(out.last(), j(c1, 4), j(c2, 5), start, out)
        return out
    }

    fun shape(contour: List<Pt>, fill: Long, alpha: Float = 1f) = Mark.Shape(listOf(contour), true, fill = fill, alpha = alpha)

    /** A filled shape with an outline of the same colour, so a closed mouth still shows as a line. */
    fun inked(contour: List<Pt>, color: Long, width: Float, alpha: Float = 1f) =
        Mark.Shape(listOf(contour), true, fill = color, stroke = color, width = width, alpha = alpha)

    // ---- the nine faces ----

    fun dots(): List<Mark> {
        val b = blink(0.3f)
        val ink = 0xFF15181CL
        return listOf(
            shape(eye(72f, 92f, 10f, 10f, -1, EyeOpts(b)), ink),
            shape(eye(128f, 92f, 10f, 10f, 1, EyeOpts(b)), ink),
            inked(mouth(100f, 132f, 34f, talkOpen()), ink, 5f),
        )
    }

    fun lantern(): List<Mark> {
        val b = blink(1.9f)
        val pulse = p.think * 0.25f * sin(t * 4f) + p.listen * 0.12f * sin(t * 7f)
        val glow = (p.glow + pulse).coerceIn(0.1f, 1.2f)
        val ex = p.gx * 7f
        val y = 92f + p.gy * 5f - 3f * p.huh
        val halo = mix(0xFFFFC861L, 0xFFFF7A2EL, p.wary)
        val core = mix(0xFFFFF1C9L, 0xFFFFD0A0L, p.wary)
        val r = 20f + 12f * glow
        val a = (0.25f + 0.6f * glow) * 0.9f
        return listOf(
            Mark.Glow(72f + ex, y, r, halo, a),
            Mark.Glow(128f + ex, y, r, halo, a),
            shape(eye(72f, 92f, 10f, 10f, -1, EyeOpts(b)), core),
            shape(eye(128f, 92f, 10f, 10f, 1, EyeOpts(b)), core),
            inked(mouth(100f, 134f, 26f, talkOpen()), mix(0xFFFFC861L, 0xFFFF8A3DL, p.wary), 3f, 0.85f),
        )
    }

    fun glass(): List<Mark> {
        val b = blink(3.1f)
        val mo = talkOpen()
        val w = 64f + 40f * p.listen - 16f * p.wary
        val cx = 100f + p.gx * 3f
        val cy = 138f + p.gy * 3f
        val k = p.smile * 10f
        val bar = mutableListOf(Pt(cx - w / 2f, cy + p.huh * 5f))
        quad(bar[0], Pt(cx, cy + 2f * k), Pt(cx + w / 2f, cy - p.huh * 5f), bar)
        val marks = mutableListOf<Mark>(
            shape(eye(70f, 90f, 15f, 15f, -1, EyeOpts(b, squircle = true, minGap = 5f)), 0xFFFFFFFFL),
            shape(eye(130f, 90f, 15f, 15f, 1, EyeOpts(b, squircle = true, minGap = 5f)), 0xFFFFFFFFL),
            Mark.Shape(listOf(bar), false, stroke = 0xFFFFFFFFL, width = 15f + mo * 11f, alpha = 0.72f + 0.28f * max(p.listen, p.talk)),
        )
        val dotAlpha = max(0f, p.listen - 0.2f)
        if (dotAlpha > 0.01f) {
            for (i in 0..2) {
                val dy = max(0f, sin(t * 6f - i * 0.9f)) * 4f * p.listen
                marks += Mark.Dot(cx - 14f + 14f * i, cy - dy, 2.8f, fill = 0xFF2458C7L, alpha = dotAlpha)
            }
        }
        return marks
    }

    fun wave(): List<Mark> {
        val b = blink(2.4f)
        val mo = talkOpen()
        val cx = 100f + p.gx * 3f
        val cy = 134f + p.gy * 3f
        val pts = ArrayList<Pt>()
        var x = -42
        while (x <= 42) {
            val u = (x + 42) / 84f
            val env = sin(PI.toFloat() * u)
            val xf = x.toFloat()
            val curve = p.smile * 9f * (1f - (xf / 42f).pow(2))
            val talk = (2f + 16f * mo) * p.talk * sin(xf * 0.42f + t * 15f) * env
            val you = 8f * p.listen * (0.6f * sin(xf * 0.7f - t * 11f) + 0.4f * sin(xf * 0.23f + t * 6.5f)) * env * (0.55f + 0.45f * sin(t * 2.7f))
            val jag = 3.5f * p.wary * (if (x % 8 == 0) 1f else -1f) * env
            val tilt = -p.huh * xf * 0.12f
            val breathe = 1.2f * (1f - p.talk) * (1f - p.listen) * sin(t * 1.3f + xf * 0.08f) * env
            pts += Pt(cx + xf, cy + curve + talk + you + jag + tilt + breathe)
            x += 2
        }
        val color = mix(mix(0xFF5EE1FFL, 0xFFFFFFFFL, p.listen), 0xFFFFB02EL, p.wary)
        val marks = mutableListOf<Mark>(
            shape(eye(72f, 90f, 7f, 7f, -1, EyeOpts(b, minGap = 3f)), 0xFFFFFFFFL),
            shape(eye(128f, 90f, 7f, 7f, 1, EyeOpts(b, minGap = 3f)), 0xFFFFFFFFL),
            Mark.Shape(listOf(pts), false, stroke = color, width = 3.5f),
        )
        val dotU = (t * 0.9f) % 1f
        val dotAlpha = max(0f, p.think - 0.2f) * sin(PI.toFloat() * dotU)
        if (dotAlpha > 0.01f) marks += Mark.Dot(cx - 42f + 84f * dotU, cy, 4.5f, fill = 0xFFFFFFFFL, alpha = dotAlpha)
        return marks
    }

    fun ripple(): List<Mark> {
        val b = blink(0.9f)
        val col = 0xFF8EF0E0L
        val ex = p.gx * 7f
        val y = 92f + p.gy * 5f
        val marks = mutableListOf<Mark>()
        val baseAlpha = (0.5f + 0.4f * p.wary) * (1f - max(p.listen, p.think)) * max(0.25f, 1f - p.sleep * 0.7f)
        val strength = max(p.listen, max(p.think * 0.7f, p.talk * 0.35f))
        for (lx in listOf(72f + ex, 128f + ex)) {
            if (baseAlpha > 0.01f) marks += Mark.Dot(lx, y, 12f - 3f * p.wary, stroke = col, width = 2f, alpha = baseAlpha)
            for (i in 0..2) {
                var f = (t * 0.75f + i / 3f) % 1f
                if (p.think > 0.5f) f = 1f - f
                val a = (1f - f) * 0.85f * strength
                if (a > 0.01f) marks += Mark.Dot(lx, y, 7f + 22f * f, stroke = col, width = 2f, alpha = a)
            }
        }
        marks += shape(eye(72f, 92f, 5.5f, 5.5f, -1, EyeOpts(b, minGap = 2.5f)), col)
        marks += shape(eye(128f, 92f, 5.5f, 5.5f, 1, EyeOpts(b, minGap = 2.5f)), col)
        marks += inked(mouth(100f, 134f, 26f, talkOpen()), col, 3f)
        return marks
    }

    fun pixel(): List<Mark> {
        val cells = ArrayList<Pair<Int, Int>>()
        fun add(c: Int, r: Int) { cells += c to r }
        val b = blink(1.4f)
        val open = p.open * b
        val gx = (p.gx * 1.2f).roundToInt()
        val gy = (p.gy * 1.2f).roundToInt()
        fun eyeAt(c0: Int, side: Int) {
            val r0 = 9 + gy - (if (p.huh > 0.5f && side > 0) 1 else 0)
            val c = c0 + gx
            when {
                p.happy > 0.5f -> { add(c, r0 + 2); add(c + 1, r0 + 1); add(c + 2, r0 + 2) }
                p.wary > 0.5f -> {
                    add(c, r0 + 2); add(c + 1, r0 + 2); add(c + 2, r0 + 2)
                    add(if (side < 0) c else c + 2, r0 + 1)
                }
                p.shut > 0.5f -> { add(c, r0 + 2); add(c + 1, r0 + 2); add(c + 2, r0 + 2) }
                p.huh > 0.5f && side > 0 -> { add(c, r0 + 1); add(c + 1, r0 + 1); add(c, r0 + 2); add(c + 1, r0 + 2) }
                else -> {
                    val rows = when {
                        open > 0.75f -> 3
                        open > 0.4f -> 2
                        open > 0.15f -> 1
                        else -> 0
                    }
                    if (rows == 0) {
                        add(c, r0 + 2); add(c + 1, r0 + 3); add(c + 2, r0 + 2)
                    } else {
                        for (r in 3 - rows until 3) for (k in 0..2) add(c + k, r0 + r)
                    }
                }
            }
        }
        eyeAt(7, -1)
        eyeAt(15, 1)
        val tq = floor(t * 8f) / 8f
        val mo = talkOpen(tq)
        val mc = 12 + gx
        val mr = 15 + gy
        fun mouthCells(vararg list: Pair<Int, Int>) = list.forEach { (c, r) -> add(mc + c, mr + r) }
        when {
            p.show < 0.4f -> Unit
            p.talk > 0.5f && mo > 0.55f -> mouthCells(-1 to 0, 0 to 0, 1 to 0, -2 to 1, 2 to 1, -2 to 2, 2 to 2, -1 to 3, 0 to 3, 1 to 3)
            p.talk > 0.5f && mo > 0.2f -> mouthCells(-1 to 0, 0 to 0, 1 to 0, -2 to 1, 2 to 1, -1 to 2, 0 to 2, 1 to 2)
            p.happy > 0.5f -> mouthCells(-3 to 0, 3 to 0, -2 to 1, 2 to 1, -1 to 2, 0 to 2, 1 to 2)
            p.huh > 0.5f -> mouthCells(-2 to 1, -1 to 0, 0 to 1, 1 to 0, 2 to 1)
            p.wary > 0.5f || p.sleep > 0.5f || p.smile < 0.1f -> mouthCells(-1 to 1, 0 to 1, 1 to 1)
            p.listen > 0.5f -> mouthCells(-1 to 0, 0 to 0, 1 to 0, -1 to 1, 1 to 1, -1 to 2, 0 to 2, 1 to 2)
            else -> mouthCells(-2 to 0, 2 to 0, -1 to 1, 0 to 1, 1 to 1)
        }
        if (p.listen > 0.5f) {
            for (i in 0..2) {
                val h = 1 + (1f + 1.4f * sin(tq * 9f + i * 2.1f)).roundToInt()
                for (k in 0 until h) add(10 + i * 2, 22 - k)
            }
        }
        if (p.think > 0.5f) {
            val step = floor(t * 3f).toInt() % 4
            for (i in 0..2) if (i < step) add(10 + i * 2, 21)
        }
        if (p.sleep > 0.5f && floor(t * 1.2f).toInt() % 2 == 0) {
            listOf(18 to 3, 19 to 3, 20 to 3, 21 to 3, 20 to 4, 19 to 5, 18 to 6, 19 to 6, 20 to 6, 21 to 6).forEach { (c, r) -> add(c, r) }
        }
        val s = 8f
        val squares = cells.map { (c, r) ->
            val x = c * s
            val y = r * s
            listOf(Pt(x, y), Pt(x + s, y), Pt(x + s, y + s), Pt(x, y + s))
        }
        return listOf(Mark.Shape(squares, true, fill = 0xFF27321FL))
    }

    fun ink(): List<Mark> {
        val ink = 0xFF1B2A41L
        val b = blink(2.8f)
        val seed = floor(t * 8f).toInt()
        val eo = EyeOpts(b, minGap = 4.5f, wobble = 1.1f, seed = seed)
        val marks = mutableListOf<Mark>(
            shape(eye(72f, 92f, 9f, 12f, -1, eo), ink),
            shape(eye(128f, 92f, 9f, 12f, 1, eo), ink),
            inked(mouth(100f, 134f, 30f, talkOpen(), wobble = 1.3f, seed = seed), ink, 6f),
        )
        // Comic sound marks beside it while it listens.
        val earAlpha = p.listen * (0.55f + 0.45f * sin(t * 7f))
        if (earAlpha > 0.02f) {
            val pulse = 2.5f * sin(t * 7f)
            val ex = p.gx * 7f
            val ears = ArrayList<List<Pt>>()
            for (side in listOf(-1f, 1f)) {
                for ((k, reach) in listOf(66f to 8f, 76f to 6f).withIndex()) {
                    val x = 100f + side * (reach.first + pulse * (1f + 0.4f * k)) + ex
                    val half = if (k == 0) 14f else 9f
                    val arc = mutableListOf(Pt(x, 92f - half + jitter(1f + k, seed)))
                    quad(arc[0], Pt(x + side * reach.second, 92f + jitter(2f + k, seed)), Pt(x, 92f + half + jitter(3f + k, seed)), arc, 8)
                    ears += arc
                }
            }
            marks += Mark.Shape(ears, false, stroke = ink, width = 4f, alpha = earAlpha)
        }
        // A scribbled swirl, drawn on while it thinks.
        val swirlAlpha = max(0f, p.think - 0.15f)
        if (swirlAlpha > 0.02f) {
            val all = ArrayList<Pt>()
            var a = 0f
            while (a <= PI.toFloat() * 4.5f) {
                val rr = 2f + a * 1.9f
                all += Pt(156f + rr * cos(a) + jitter(a * 10f, seed) * 0.6f, 52f + rr * sin(a) * 0.85f + jitter(a * 10f + 3f, seed) * 0.6f)
                a += 0.35f
            }
            val shown = (all.size * min(1f, ((t * 0.7f) % 1f) * 1.25f)).toInt().coerceAtLeast(2)
            marks += Mark.Shape(listOf(all.take(shown)), false, stroke = ink, width = 3f, alpha = swirlAlpha)
        }
        return marks
    }

    fun shadow(): List<Mark> {
        val b = blink(3.6f)
        val col = mix(0xFF7CFFCBL, 0xFFFFB02EL, p.wary)
        val dim = 1f - 0.75f * p.sleep
        val bright = 0.6f + 0.4f * max(p.listen, p.glow)
        val le = eye(70f, 90f, 17f, 10f, -1, EyeOpts(b, lens = true, minGap = 3f))
        val re = eye(130f, 90f, 17f, 10f, 1, EyeOpts(b, lens = true, minGap = 3f))
        val haze = dim * (0.12f + 0.2f * p.listen + 0.1f * p.wary)
        val marks = mutableListOf<Mark>(
            Mark.Shape(listOf(le, re), true, stroke = col, width = 10f, alpha = haze),
            Mark.Shape(listOf(le, re), true, fill = col, alpha = (dim * bright).coerceIn(0f, 1f)),
        )
        val mouthAlpha = min(1f, p.talk * 1.6f)
        if (mouthAlpha > 0.02f) marks += inked(mouth(100f, 134f, 24f, talkOpen()), col, 3f, mouthAlpha)
        return marks
    }

    fun paper(): List<Mark> {
        val b = blink(0.6f)
        val shade = 0xFFD9963FL
        val dark = 0xFF3A2A20L
        val base = 0.32f * (1f - p.wary) * (1f - 0.8f * p.sleep) * (1f - p.huh) * (1f - 0.8f * (1f - p.show))
        val le = eye(70f, 90f, 16f, 14f, -1, EyeOpts(b, minGap = 4f))
        val re = eye(130f, 90f, 16f, 14f, 1, EyeOpts(b, minGap = 4f))
        val m = mouth(100f, 132f, 30f, max(talkOpen(), base), openH = 9f)
        val px = p.gx * 7f + p.gx * 6f
        val py = p.gy * 5f + p.gy * 5f
        val pr = 5.5f + 1.8f * p.listen - 1.2f * p.wary
        // Pupils hide behind the lid as the eye closes, rather than peeking through the slit.
        val pupilAlpha = (1f - p.happy) * ((p.open * b - 0.15f) / 0.25f).coerceIn(0f, 1f)
        val marks = mutableListOf<Mark>(
            Mark.Shape(listOf(le, re), true, fill = shade, dx = 2.5f, dy = 3.5f),
            Mark.Shape(listOf(m), true, fill = shade, stroke = shade, width = 2f, dx = 1.5f, dy = 2.5f),
            Mark.Shape(listOf(le, re), true, fill = 0xFFFFFFFFL),
        )
        if (pupilAlpha > 0.01f) {
            marks += Mark.Dot(70f + px, 92f + py, pr, fill = dark, alpha = pupilAlpha, clip = le)
            marks += Mark.Dot(130f + px, 92f + py - 6f * p.huh, pr, fill = dark, alpha = pupilAlpha, clip = re)
        }
        marks += inked(m, dark, 2f)
        return marks
    }
}
