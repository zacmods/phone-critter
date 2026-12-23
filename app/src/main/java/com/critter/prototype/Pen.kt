package com.critter.prototype

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// A small drawing layer for the critter's forms (from 0.26). The forms were designed as live sketches
// on the "Looks and Behavior Hunt" canvas, drawn with a web page's 2D canvas; [Ctx] works the same way
// (fill and stroke styles, paths, save and restore, gradients, a glow), so each form's code here reads
// almost line for line like its sketch. [Pen] is what actually draws: PenAndroid.kt on the phone,
// devcheck's SVG pen in Claude's workspace (so every form can be looked at before it ships).
// No Android code in here: the logic tests compile it.

const val TAU = 6.2831855f
const val PIF = 3.1415927f

fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun clampF(v: Float, lo: Float, hi: Float): Float = max(lo, min(hi, v))

/** A smooth wobble between about -1 and 1, the same as the sketches' noise(). */
fun wobble(t: Float, s: Float): Float = sin(t * 1.3f + s) * 0.5f + sin(t * 2.7f + s * 1.7f) * 0.3f + sin(t * 5.1f + s * 3.1f) * 0.2f

/** A colour as ARGB, from 0–255 channels and an alpha from 0 to 1. */
fun rgba(r: Int, g: Int, b: Int, a: Float = 1f): Int =
    ((clampF(a, 0f, 1f) * 255f + 0.5f).toInt() shl 24) or ((r.coerceIn(0, 255)) shl 16) or ((g.coerceIn(0, 255)) shl 8) or b.coerceIn(0, 255)

/** An opaque colour from 0xRRGGBB. */
fun rgb(hex: Int): Int = (0xFF shl 24) or (hex and 0xFFFFFF)

/** [argb] with its alpha multiplied by [a]. */
fun fade(argb: Int, a: Float): Int {
    val alpha = ((argb ushr 24) and 0xFF) / 255f * clampF(a, 0f, 1f)
    return ((alpha * 255f + 0.5f).toInt() shl 24) or (argb and 0xFFFFFF)
}

/** True when a colour is dark enough that text on it should be light. */
fun isDark(argb: Int): Boolean {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return (0.299f * r + 0.587f * g + 0.114f * b) < 140f
}

/** What fills or strokes a shape. */
sealed class PenInk {
    class Solid(val argb: Int) : PenInk()
    class Linear(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val stops: FloatArray, val colors: IntArray) : PenInk()

    /** One centre, as Android draws it. The sketches' two-centre gradients are folded into this (see [Gradient]). */
    class Radial(val cx: Float, val cy: Float, val r: Float, val stops: FloatArray, val colors: IntArray) : PenInk()
}

/** A gradient being built, as with the sketches' createLinearGradient and createRadialGradient. */
class Gradient private constructor(
    private val radial: Boolean,
    private val a: Float, private val b: Float, private val c: Float, private val d: Float,
    private val r0: Float, private val r1: Float,
) {
    private val stops = ArrayList<Float>()
    private val colors = ArrayList<Int>()

    fun addColorStop(at: Float, argb: Int): Gradient {
        stops += clampF(at, 0f, 1f)
        colors += argb
        return this
    }

    fun ink(): PenInk {
        if (colors.isEmpty()) return PenInk.Solid(0)
        if (colors.size == 1) return PenInk.Solid(colors[0])
        if (!radial) return PenInk.Linear(a, b, c, d, stops.toFloatArray(), colors.toIntArray())
        // Inner radius: the stops start that far out.
        val inner = if (r1 > 0f) clampF(r0 / r1, 0f, 0.99f) else 0f
        val s = FloatArray(stops.size) { inner + stops[it] * (1f - inner) }
        return PenInk.Radial(c, d, max(0.5f, r1), s, colors.toIntArray())
    }

    companion object {
        fun linear(x0: Float, y0: Float, x1: Float, y1: Float) = Gradient(false, x0, y0, x1, y1, 0f, 0f)
        fun radial(x0: Float, y0: Float, r0: Float, x1: Float, y1: Float, r1: Float) = Gradient(true, x0, y0, x1, y1, r0, r1)
    }
}

/** One step of a path. Arcs that aren't whole ovals are already turned into short lines. */
sealed class PathOp {
    class Move(val x: Float, val y: Float) : PathOp()
    class Line(val x: Float, val y: Float) : PathOp()
    class Quad(val cx: Float, val cy: Float, val x: Float, val y: Float) : PathOp()
    class Cubic(val c1x: Float, val c1y: Float, val c2x: Float, val c2y: Float, val x: Float, val y: Float) : PathOp()

    /** A whole ellipse, turned by [rotation] radians. */
    class Oval(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val rotation: Float) : PathOp()
    object Close : PathOp()
}

/** Where drawing actually goes. Transforms apply to everything drawn after them, until [restore]. */
interface Pen {
    fun save()
    fun restore()
    fun translate(x: Float, y: Float)
    fun rotate(radians: Float)
    fun scale(sx: Float, sy: Float)
    fun clip(path: List<PathOp>)

    /** [stroke] 0 fills; above 0 it's the line width. [glowBlur] 0 means no glow. */
    fun draw(path: List<PathOp>, ink: PenInk, alpha: Float, stroke: Float, round: Boolean, glowColor: Int, glowBlur: Float, additive: Boolean)
}

/**
 * A pen that draws nothing, for the logic tests. It does follow transforms, to measure how much of the
 * screen each draw covers (0.27.5), in the units the art is drawn in (the roam space is 390 wide).
 */
class NoPen : Pen {
    var draws = 0

    /** Draws with a glow (0.27.2). Each is a blurred shadow the phone's graphics chip redraws every frame. */
    var glows = 0

    /**
     * The area the glows cover, each one's bounds grown by its blur (0.27.5). On the A15 this, not the count,
     * matched how slow a body was: Abyss's 37 small glows ran at 99% of the screen's pace, Kitsune's 14 large ones at 71%.
     */
    var glowArea = 0.0

    /** The area all draws cover, glowing or not: how much the graphics chip paints over and over. */
    var paintArea = 0.0

    // The transform now, as a 2D affine matrix: x' = a*x + c*y + e, y' = b*x + d*y + f.
    private var m = floatArrayOf(1f, 0f, 0f, 1f, 0f, 0f)
    private val saved = ArrayList<FloatArray>()

    override fun save() { saved += m.copyOf() }
    override fun restore() { if (saved.isNotEmpty()) m = saved.removeAt(saved.size - 1) }
    override fun translate(x: Float, y: Float) {
        m[4] += m[0] * x + m[2] * y
        m[5] += m[1] * x + m[3] * y
    }
    override fun rotate(radians: Float) {
        val cs = kotlin.math.cos(radians); val sn = kotlin.math.sin(radians)
        val a = m[0] * cs + m[2] * sn; val b = m[1] * cs + m[3] * sn
        val c = -m[0] * sn + m[2] * cs; val d = -m[1] * sn + m[3] * cs
        m[0] = a; m[1] = b; m[2] = c; m[3] = d
    }
    override fun scale(sx: Float, sy: Float) {
        m[0] *= sx; m[1] *= sx; m[2] *= sy; m[3] *= sy
    }
    override fun clip(path: List<PathOp>) {}

    /** How much the transform now stretches lengths, roughly. */
    private fun stretch(): Float = kotlin.math.sqrt(kotlin.math.abs(m[0] * m[3] - m[1] * m[2]))

    override fun draw(path: List<PathOp>, ink: PenInk, alpha: Float, stroke: Float, round: Boolean, glowColor: Int, glowBlur: Float, additive: Boolean) {
        var x0 = Float.POSITIVE_INFINITY; var y0 = Float.POSITIVE_INFINITY
        var x1 = Float.NEGATIVE_INFINITY; var y1 = Float.NEGATIVE_INFINITY
        fun take(x: Float, y: Float) {
            val tx = m[0] * x + m[2] * y + m[4]; val ty = m[1] * x + m[3] * y + m[5]
            if (tx < x0) x0 = tx; if (tx > x1) x1 = tx; if (ty < y0) y0 = ty; if (ty > y1) y1 = ty
        }
        for (op in path) {
            when (op) {
                is PathOp.Move -> { check(op.x.isFinite() && op.y.isFinite()) { "a point that isn't a number" }; take(op.x, op.y) }
                is PathOp.Line -> { check(op.x.isFinite() && op.y.isFinite()) { "a point that isn't a number" }; take(op.x, op.y) }
                is PathOp.Quad -> { take(op.cx, op.cy); take(op.x, op.y) }
                is PathOp.Cubic -> { take(op.c1x, op.c1y); take(op.c2x, op.c2y); take(op.x, op.y) }
                is PathOp.Oval -> {
                    check(op.rx >= 0f && op.ry >= 0f && op.cx.isFinite()) { "an oval of size ${op.rx}, ${op.ry}" }
                    val r = maxOf(op.rx, op.ry)
                    take(op.cx - r, op.cy - r); take(op.cx + r, op.cy + r); take(op.cx - r, op.cy + r); take(op.cx + r, op.cy - r)
                }
                PathOp.Close -> {}
            }
        }
        draws++
        if (x0 > x1) return
        val k = stretch()
        val pad = if (stroke > 0f) stroke * k / 2f else 0f
        val w = (x1 - x0) + 2 * pad; val h = (y1 - y0) + 2 * pad
        if (alpha > 0f) paintArea += w.toDouble() * h
        if (glowBlur > 0f && (glowColor ushr 24) != 0 && alpha > 0f) {
            glows++
            val b = glowBlur * k
            glowArea += (w + 2 * b).toDouble() * (h + 2 * b)
        }
    }
}

/** The canvas-like drawing context the forms use. */
class Ctx(val pen: Pen) {
    private var ops = ArrayList<PathOp>()
    private var fillInk: PenInk = PenInk.Solid(rgb(0x000000))
    private var strokeInk: PenInk = PenInk.Solid(rgb(0x000000))
    var lineWidth = 1f
    var roundCap = false
    var alpha = 1f
    var glowColor = 0
    var glowBlur = 0f
    var additive = false

    private class Saved(val fill: PenInk, val stroke: PenInk, val lineWidth: Float, val round: Boolean, val alpha: Float, val glowColor: Int, val glowBlur: Float, val additive: Boolean)
    private val stack = ArrayList<Saved>()

    fun fs(argb: Int) { fillInk = PenInk.Solid(argb) }
    fun fs(gradient: Gradient) { fillInk = gradient.ink() }
    fun ss(argb: Int) { strokeInk = PenInk.Solid(argb) }
    fun ss(gradient: Gradient) { strokeInk = gradient.ink() }

    fun save() {
        stack += Saved(fillInk, strokeInk, lineWidth, roundCap, alpha, glowColor, glowBlur, additive)
        pen.save()
    }

    fun restore() {
        val s = stack.removeLastOrNull() ?: return
        fillInk = s.fill; strokeInk = s.stroke; lineWidth = s.lineWidth; roundCap = s.round
        alpha = s.alpha; glowColor = s.glowColor; glowBlur = s.glowBlur; additive = s.additive
        pen.restore()
    }

    fun translate(x: Float, y: Float) = pen.translate(x, y)
    fun rotate(radians: Float) = pen.rotate(radians)
    fun scale(sx: Float, sy: Float) = pen.scale(sx, sy)

    fun beginPath() { ops = ArrayList() }
    fun moveTo(x: Float, y: Float) { ops += PathOp.Move(x, y) }
    fun lineTo(x: Float, y: Float) { ops += if (ops.isEmpty()) PathOp.Move(x, y) else PathOp.Line(x, y) }
    fun quadTo(cx: Float, cy: Float, x: Float, y: Float) { if (ops.isEmpty()) ops += PathOp.Move(cx, cy); ops += PathOp.Quad(cx, cy, x, y) }
    fun cubicTo(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) { if (ops.isEmpty()) ops += PathOp.Move(c1x, c1y); ops += PathOp.Cubic(c1x, c1y, c2x, c2y, x, y) }
    fun closePath() { if (ops.isNotEmpty()) ops += PathOp.Close }

    /** As the sketches' arc(): a whole circle on a fresh path is an oval; anything else, short lines. */
    fun arc(x: Float, y: Float, r: Float, a0: Float = 0f, a1: Float = TAU) = ellipse(x, y, r, r, 0f, a0, a1)

    fun ellipse(x: Float, y: Float, rx: Float, ry: Float, rotation: Float = 0f, a0: Float = 0f, a1: Float = TAU) {
        val ex = abs(rx)
        val ey = abs(ry)
        if (a1 - a0 >= TAU - 0.01f && (ops.isEmpty() || ops.last() === PathOp.Close)) {
            ops += PathOp.Oval(x, y, ex, ey, rotation)
            return
        }
        val n = clampF(max(ex, ey) * 0.6f, 10f, 56f).toInt()
        val cr = cos(rotation)
        val sr = sin(rotation)
        for (i in 0..n) {
            val a = a0 + (a1 - a0) * i / n
            val px = cos(a) * ex
            val py = sin(a) * ey
            val wx = x + px * cr - py * sr
            val wy = y + px * sr + py * cr
            if (i == 0) lineTo(wx, wy) else ops += PathOp.Line(wx, wy)
        }
    }

    fun rect(x: Float, y: Float, w: Float, h: Float) {
        ops += PathOp.Move(x, y); ops += PathOp.Line(x + w, y); ops += PathOp.Line(x + w, y + h); ops += PathOp.Line(x, y + h); ops += PathOp.Close
    }

    /** A rectangle with rounded corners, as a path. */
    fun roundRect(x: Float, y: Float, w: Float, h: Float, r0: Float) {
        val r = minOf(r0, w / 2f, h / 2f).coerceAtLeast(0f)
        moveTo(x + r, y); lineTo(x + w - r, y)
        arc(x + w - r, y + r, r, -PIF / 2f, 0f); lineTo(x + w, y + h - r)
        arc(x + w - r, y + h - r, r, 0f, PIF / 2f); lineTo(x + r, y + h)
        arc(x + r, y + h - r, r, PIF / 2f, PIF); lineTo(x, y + r)
        arc(x + r, y + r, r, PIF, PIF * 1.5f); closePath()
    }

    fun fill() { if (ops.isNotEmpty()) pen.draw(ops, fillInk, alpha, 0f, roundCap, glowColor, glowBlur, additive) }
    fun stroke() { if (ops.isNotEmpty()) pen.draw(ops, strokeInk, alpha, max(0.1f, lineWidth), roundCap, glowColor, glowBlur, additive) }
    fun clip() { if (ops.isNotEmpty()) pen.clip(ops) }

    fun fillRect(x: Float, y: Float, w: Float, h: Float) {
        val r = listOf(PathOp.Move(x, y), PathOp.Line(x + w, y), PathOp.Line(x + w, y + h), PathOp.Line(x, y + h), PathOp.Close)
        pen.draw(r, fillInk, alpha, 0f, false, glowColor, glowBlur, additive)
    }

    /** One circle filled, without disturbing the path being built. The forms do this a lot. */
    fun dot(x: Float, y: Float, r: Float) {
        pen.draw(listOf(PathOp.Oval(x, y, abs(r), abs(r), 0f)), fillInk, alpha, 0f, false, glowColor, glowBlur, additive)
    }

    fun linear(x0: Float, y0: Float, x1: Float, y1: Float) = Gradient.linear(x0, y0, x1, y1)
    fun radial(x0: Float, y0: Float, r0: Float, x1: Float, y1: Float, r1: Float) = Gradient.radial(x0, y0, r0, x1, y1, r1)

    fun glow(argb: Int, blur: Float) { glowColor = argb; glowBlur = blur }
    fun noGlow() { glowBlur = 0f }
}
