package com.critter.prototype

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

// Shared pieces for drawing the forms (Forms*.kt). No Android code.

/**
 * How a form is drawn. [den] is its own background (when the owner has that on); [body] is the critter;
 * [face] is its own talking face (0.27), drawn around 195, 370 in the same units, about 340 across.
 */
interface FormArt {
    fun den(g: Ctx, s: Roamer, w: Float, h: Float) {}
    fun body(g: Ctx, s: Roamer, dt: Float)
    fun face(g: Ctx, f: FaceFrame)
}

/**
 * One moment of a body's talking face: [t] seconds, eyes open by [blink] (0 shut, 1 open), mouth open by
 * [mouth], and where it's looking ([look], in the same units, or null for straight out).
 */
class FaceFrame(val t: Float, val blink: Float, val mouth: Float, val look: RoamPt? = null) {
    /** How far to shift the eyes sideways toward what it's looking at. */
    fun lx(cx: Float = 195f, div: Float = 50f, lim: Float = 4f): Float = look?.let { clampF((it.x - cx) / div, -lim, lim) } ?: 0f
    fun ly(cy: Float = 370f, div: Float = 60f, lim: Float = 3f): Float = look?.let { clampF((it.y - cy) / div, -lim, lim) } ?: 0f
}

/** Where a talking face sits, in form units. */
const val FACE_CX = 195f
const val FACE_CY = 370f

/**
 * Points along where it's been, from its head back, [gap] apart: the shape of a long body (the ink line,
 * the dragon, the koi). Padded out behind if it hasn't gone far yet.
 */
fun spine(s: Roamer, n: Int, gap: Float): Array<RoamPt> {
    val pts = ArrayList<RoamPt>(n)
    pts += RoamPt(s.x, s.y)
    var acc = 0f
    var i = s.hist.size - 1
    while (i > 0 && pts.size < n) {
        val a = s.hist[i]
        val b = s.hist[i - 1]
        acc += hypot(a.x - b.x, a.y - b.y)
        if (acc >= gap) { pts += RoamPt(b.x, b.y); acc = 0f }
        i--
    }
    while (pts.size < n) {
        val l = pts[pts.size - 1]
        val p = if (pts.size >= 2) pts[pts.size - 2] else RoamPt(l.x + cos(s.hd), l.y + sin(s.hd))
        val dx = l.x - p.x
        val dy = l.y - p.y
        val d = max(0.001f, hypot(dx, dy))
        pts += RoamPt(l.x + dx / d * gap, l.y + dy / d * gap)
    }
    return pts.toTypedArray()
}

/** The same points pulled into a spiral around its head as it falls asleep ([amt] 0 to 1). */
fun curlTo(s: Roamer, pts: Array<RoamPt>, amt: Float, r0: Float, dr: Float, da: Float): Array<RoamPt> {
    if (amt <= 0.001f) return pts
    return Array(pts.size) { i ->
        val a = s.hd + PIF + i * da
        val r = r0 + i * dr
        RoamPt(lerpF(pts[i].x, s.x + cos(a) * r, amt), lerpF(pts[i].y, s.y + sin(a) * r, amt))
    }
}

/** Sideways from each point, for giving a body width. */
fun normals(pts: Array<RoamPt>): Array<RoamPt> = Array(pts.size) { i ->
    val a = pts[max(0, i - 1)]
    val b = pts[minOf(pts.size - 1, i + 1)]
    val dx = b.x - a.x
    val dy = b.y - a.y
    val d = max(0.001f, hypot(dx, dy))
    RoamPt(-dy / d, dx / d)
}

/** Which way a side-on body faces: the way it last went, so it doesn't flip when it stops. */
class Facing {
    var f = 1f
        private set

    fun of(s: Roamer): Float {
        if (kotlin.math.abs(s.vx) > 8f) f = if (s.vx > 0f) 1f else -1f
        return f
    }
}

/** The angle from it to where it's looking, or [otherwise]. */
fun lookAngle(s: Roamer, fromX: Float, fromY: Float, otherwise: Float): Float {
    val l = s.look ?: return otherwise
    return kotlin.math.atan2(l.y - fromY, l.x - fromX)
}

/** An angle brought into -pi to pi. */
fun wrapAngle(a0: Float): Float {
    var a = a0
    while (a > PIF) a -= TAU
    while (a < -PIF) a += TAU
    return a
}
