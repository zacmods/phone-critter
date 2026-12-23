package com.critter.prototype

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

// The second row of the canvas: G Koi, H Moth, I Raven, J Jellyfish, K Scarab, L Dragon, M Kitsune, N Abyss.

private val SIDES = intArrayOf(-1, 1)

class KoiArt : FormArt {
    private class Ripple(val x: Float, val y: Float, var r: Float, var a: Float)
    private val ripples = ArrayList<Ripple>()
    private var rippleT = 0f
    private var lastLook: RoamPt? = null

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.linear(0f, 0f, 0f, h).addColorStop(0f, rgb(0x0D2026)).addColorStop(1f, rgb(0x081418)))
        g.fillRect(0f, 0f, w, h)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        rippleT -= dt
        if ((s.speed > 20f && rippleT <= 0f) || s.pokeT > 0.97f) { ripples += Ripple(s.x, s.y, 6f, 0.22f); rippleT = 0.9f }
        val look = s.look
        if (look != null && look !== lastLook) ripples += Ripple(look.x, look.y, 4f, 0.35f)
        lastLook = look
        g.lineWidth = 1f
        val it = ripples.iterator()
        while (it.hasNext()) {
            val rp = it.next()
            rp.r += dt * 34f; rp.a -= dt * 0.09f
            if (rp.a <= 0f) { it.remove(); continue }
            g.ss(rgba(220, 240, 240, rp.a)); g.beginPath(); g.arc(rp.x, rp.y, rp.r); g.stroke()
        }
        val n = 15
        var pts = spine(s, n, 5.2f)
        val sw = 1.5f + min(1f, s.speed / 70f) * 4f
        val nm0 = normals(pts)
        pts = Array(n) { i -> val k = i.toFloat() / n; val o = sin(s.t * (if (s.sleepy > 0.5f) 2f else 6f) - i * 0.55f) * sw * k; RoamPt(pts[i].x + nm0[i].x * o, pts[i].y + nm0[i].y * o) }
        val nm = normals(pts)
        fun wd(i: Int): Float = 11f * sin(PIF * (i + 1.2f) / (n + 1.4f)).pow(0.75f) * (if (i < 3) 0.75f + i * 0.09f else 1f)
        g.fs(rgba(240, 236, 226, 0.45f))
        for (sd in SIDES) {
            val p = pts[4]; val q = nm[4]; val fs = sin(s.t * 3f + sd) * 0.3f
            g.beginPath(); g.ellipse(p.x + q.x * sd * 14f, p.y + q.y * sd * 14f, 9f, 4f, atan2(q.y, q.x) + sd * (0.6f + fs)); g.fill()
        }
        val tl = pts[n - 1]; val tn = nm[n - 1]; val back = pts[n - 3]
        val tsw = sin(s.t * 6f - n * 0.55f) * 6f
        g.beginPath(); g.moveTo(back.x, back.y)
        g.quadTo(tl.x + tn.x * (12f + tsw), tl.y + tn.y * (12f + tsw), tl.x + (tl.x - back.x) * 0.9f + tn.x * 10f, tl.y + (tl.y - back.y) * 0.9f + tn.y * 10f)
        g.lineTo(tl.x + (tl.x - back.x) * 0.9f - tn.x * 10f, tl.y + (tl.y - back.y) * 0.9f - tn.y * 10f)
        g.quadTo(tl.x - tn.x * (12f - tsw), tl.y - tn.y * (12f - tsw), back.x, back.y); g.fill()
        fun outline() {
            g.beginPath()
            for (i in 0 until n) { val w = wd(i); g.lineTo(pts[i].x + nm[i].x * w, pts[i].y + nm[i].y * w) }
            for (i in n - 1 downTo 0) { val w = wd(i); g.lineTo(pts[i].x - nm[i].x * w, pts[i].y - nm[i].y * w) }
            g.closePath()
        }
        outline(); g.fs(rgb(0xEEEAE1)); g.fill()
        g.save(); outline(); g.clip(); g.fs(rgb(0xD4522A))
        for ((i, rad, o) in listOf(Triple(1, 7f, 0f), Triple(6, 8f, 3f), Triple(9, 6f, -4f))) {
            val p = pts[i]; val q = nm[i]
            g.beginPath(); g.ellipse(p.x + q.x * o, p.y + q.y * o, rad * 1.3f, rad, atan2(q.y, q.x) + 1.571f); g.fill()
        }
        g.restore()
        g.fs(rgb(0x0D2026))
        for (sd in SIDES) { val p = pts[1]; val q = nm[1]; g.dot(p.x + q.x * sd * 6f, p.y + q.y * sd * 6f, if (s.blink < 0.5f) 0.6f else 1.5f) }
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.fs(rgb(0xEEEAE1)); g.beginPath(); g.ellipse(cx, cy, 118f, 128f); g.fill()
        g.fs(rgb(0xD4522A)); g.dot(cx, cy - 74f, 30f)
        g.fs(rgb(0x0D2026)); for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sd * 50f + f.lx(), cy - 14f + f.ly(), 9f, 9f * f.blink); g.fill() }
        val m = f.mouth
        g.fs(rgb(0xB8A48F)); g.beginPath(); g.ellipse(cx, cy + 50f, 17f + m * 5f, 7f + m * 17f); g.fill()
        g.fs(rgb(0x0D2026)); g.beginPath(); g.ellipse(cx, cy + 50f, 11f + m * 4f, 3f + m * 13f); g.fill()
    }
}

class MothArt(private val r: Random) : FormArt {
    private var flapP = 0f
    private class Dust(val x: Float, var y: Float, var a: Float)
    private val dust = ArrayList<Dust>()

    private fun wings(g: Ctx, sx: Float, eyes: Boolean = true) {
        for (sd in SIDES) {
            g.save(); g.scale(sd * sx, 1f)
            g.fs(rgb(0xB39E86)); g.beginPath(); g.moveTo(1f, 2f); g.quadTo(36f, 2f, 40f, 26f); g.quadTo(20f, 40f, 2f, 16f); g.closePath(); g.fill()
            g.fs(rgb(0xCBBBA5)); g.beginPath(); g.moveTo(1f, -6f); g.quadTo(28f, -36f, 58f, -22f); g.quadTo(52f, 4f, 4f, 5f); g.closePath(); g.fill()
            g.ss(rgba(60, 44, 34, 0.35f)); g.lineWidth = 1f
            for (k in floatArrayOf(0.35f, 0.6f, 0.82f)) {
                g.beginPath(); g.moveTo(8f + k * 10f, -10f + k * 12f); g.quadTo(26f * k + 14f, -30f * k + 6f, 52f * k + 4f, -20f * k + 2f); g.stroke()
            }
            if (eyes) {
                g.fs(rgb(0xE8DCC6)); g.dot(26f, 20f, 6.5f)
                g.fs(rgb(0x33271F)); g.dot(26f, 20f, 4.2f)
                g.fs(rgb(0xE8DCC6)); g.dot(27.2f, 18.8f, 1.1f)
            }
            g.restore()
        }
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.radial(w / 2f, h * 0.36f, 40f, w / 2f, h * 0.5f, 620f).addColorStop(0f, rgb(0x2A2630)).addColorStop(1f, rgb(0x141217)))
        g.fillRect(0f, 0f, w, h)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val look = s.look
        if (look != null) {
            g.fs(g.radial(look.x, look.y, 0f, look.x, look.y, 110f).addColorStop(0f, rgba(255, 236, 200, 0.18f * s.lookT / 2.8f)).addColorStop(1f, rgba(255, 236, 200, 0f)))
            g.dot(look.x, look.y, 110f)
        }
        val moving = s.speed > 12f
        flapP += dt * (if (moving) 26f else 1.4f)
        val sx = if (moving) 0.35f + 0.65f * abs(cos(flapP)) else 0.94f + 0.06f * sin(flapP)
        if (moving && r.nextFloat() < dt * 8f) dust += Dust(s.x, s.y, 0.5f)
        val it = dust.iterator()
        while (it.hasNext()) {
            val d = it.next(); d.y += dt * 12f; d.a -= dt * 0.5f
            if (d.a <= 0f) { it.remove(); continue }
            g.fs(rgba(220, 205, 180, d.a)); g.fillRect(d.x, d.y, 1.2f, 1.2f)
        }
        g.save(); g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        val sc = 0.62f * (1f - s.sleepy * 0.1f); g.scale(sc, sc)
        wings(g, sx)
        g.fs(rgb(0x7E6B58)); g.beginPath(); g.ellipse(0f, 4f, 4.5f, 15f); g.fill()
        g.fs(rgb(0x9C8770)); g.dot(0f, -9f, 5f)
        g.ss(rgb(0xA8927A)); g.lineWidth = 1.4f
        for (sd in SIDES) {
            g.beginPath(); g.moveTo(sd * 2f, -13f); g.quadTo(sd * 10f, -26f, sd * 16f, -28f); g.stroke()
            for (k in 0 until 5) { val u = 0.3f + k * 0.15f; g.beginPath(); g.moveTo(sd * (2f + u * 13f), -13f - u * 14f); g.lineTo(sd * (5f + u * 13f), -16f - u * 13f); g.stroke() }
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY + 10f); g.scale(3.1f, 3.1f)
        g.alpha = 0.92f; wings(g, 1f, eyes = false); g.alpha = 1f
        g.fs(rgb(0x8A7662)); g.beginPath(); g.ellipse(0f, 6f, 7f, 20f); g.fill()
        g.restore()
        val cx = FACE_CX; val cy = FACE_CY
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0xEBDFC9)); g.beginPath(); g.ellipse(cx + sd * 60f, cy + 4f, 20f, 20f * f.blink); g.fill()
            g.fs(rgb(0x2E231C)); g.beginPath(); g.ellipse(cx + sd * 60f + f.lx(div = 60f, lim = 3f), cy + 4f, 13f, 13f * f.blink); g.fill()
        }
        g.ss(rgb(0x3A2C23)); g.lineWidth = 3f; g.roundCap = true
        g.beginPath(); g.moveTo(cx - 14f, cy + 58f); g.quadTo(cx, cy + 62f + f.mouth * 16f, cx + 14f, cy + 58f); g.stroke(); g.roundCap = false
    }
}

class RavenArt : FormArt {
    private val face = Facing()
    private var dist = 0f
    private var flapP = 0f
    private var tilt = 0f
    private val inkC = rgb(0x121214)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0xD8D7D2)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val flying = s.speed > 70f
        dist += s.speed * dt
        flapP += dt * (if (flying) 13f else 0f)
        tilt = lerpF(tilt, if (flying) clampF(atan2(s.vy, abs(s.vx)) * 0.6f, -0.6f, 0.6f) else 0f, clampF(dt * 5f, 0f, 1f))
        val hop = if (!flying && s.speed > 8f) abs(sin(dist * 0.09f)) * 7f else 0f
        g.save(); g.translate(s.x, s.y - hop); g.scale(f * 1.05f, 1.05f); g.rotate(tilt * f)
        if (!flying) { g.fs(rgba(0, 0, 0, 0.10f)); g.beginPath(); g.ellipse(0f, 24f + hop, 18f, 3f); g.fill() }
        g.fs(inkC); g.ss(inkC)
        g.beginPath(); g.moveTo(-16f, 2f); g.lineTo(-40f, 4f); g.lineTo(-37f, 12f); g.closePath(); g.fill()
        g.beginPath(); g.ellipse(0f, 0f, 22f, 13f, -0.15f); g.fill()
        if (!flying) {
            g.lineWidth = 2f
            val st = if (s.speed > 8f) sin(dist * 0.18f) * 4f else 0f
            g.beginPath(); g.moveTo(-2f, 10f); g.lineTo(-4f + st, 24f); g.moveTo(4f, 10f); g.lineTo(3f - st, 24f); g.stroke()
        }
        val tuck = s.sleepy
        val hx = lerpF(20f, 13f, tuck)
        val hy = lerpF(-11f, -4f, tuck)
        val look = s.look
        val ha = if (look != null) clampF(atan2(look.y - s.y, (look.x - s.x) * f) * 0.5f, -0.5f, 0.5f) else 0f
        g.save(); g.translate(hx, hy); g.rotate(ha + if (s.pose == RoamPose.Sniff) sin(s.t * 9f) * 0.25f else 0f)
        g.dot(0f, 0f, 9.5f)
        val open = if (s.pokeT > 0.3f) 0.25f else 0f
        g.beginPath(); g.moveTo(6f, -4f); g.lineTo(22f, -1f + open * 4f); g.lineTo(7f, 2f); g.closePath(); g.fill()
        g.beginPath(); g.moveTo(7f, 2f); g.lineTo(19f, 3f + open * 14f); g.lineTo(6f, 5f); g.closePath(); g.fill()
        if (tuck < 0.6f && s.blink > 0.5f) { g.fs(rgb(0xC9C8C2)); g.dot(3f, -2.5f, 1.7f) }
        g.restore()
        if (flying) {
            val fl = sin(flapP)
            for (backWing in intArrayOf(1, 0)) {
                g.fs(if (backWing == 1) rgb(0x2A2A2D) else inkC)
                val k = if (backWing == 1) -0.8f else 1f
                g.beginPath(); g.moveTo(6f, -6f); g.quadTo(-4f, -8f - 26f * fl * k, -30f, -12f - 34f * fl * k)
                g.lineTo(-34f, -6f - 30f * fl * k); g.lineTo(-26f, -2f - 22f * fl * k); g.quadTo(-14f, 0f, -8f, 2f); g.closePath(); g.fill()
            }
        } else {
            g.fs(rgb(0x26262A)); g.beginPath(); g.ellipse(-4f, -2f, 16f, 7f, -0.2f); g.fill()
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY - 10f
        g.fs(inkC)
        g.beginPath(); g.moveTo(cx - 110f, cy + 40f)
        for (i in 0..12) { val a = PIF + i / 12f * PIF; val r = 118f + (i % 2) * 10f; g.lineTo(cx + cos(a) * r, cy + 10f + sin(a) * r) }
        g.quadTo(cx + 116f, cy + 120f, cx, cy + 150f); g.quadTo(cx - 116f, cy + 120f, cx - 110f, cy + 40f); g.fill()
        val lx = f.lx(div = 60f, lim = 3f); val ly = f.ly(lim = 2f)
        g.fs(rgb(0xE4E3DD)); for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sd * 42f + lx, cy - 18f + ly, 8f, 8f * f.blink); g.fill() }
        val m = f.mouth
        g.fs(rgb(0x36363B)); g.beginPath(); g.moveTo(cx - 13f, cy + 22f + m * 4f); g.lineTo(cx + 13f, cy + 22f + m * 4f); g.lineTo(cx, cy + 62f + m * 26f); g.closePath(); g.fill()
        g.fs(rgb(0x2B2B30)); g.beginPath(); g.moveTo(cx - 24f, cy + 6f); g.lineTo(cx + 24f, cy + 6f); g.lineTo(cx, cy + 58f - m * 6f); g.closePath(); g.fill()
    }
}

class JellyfishArt : FormArt {
    private var pulse = 0f

    private fun bell(g: Ctx, w: Float, h: Float, glow: Float) {
        g.beginPath(); g.moveTo(-w, 0f)
        g.cubicTo(-w, -h * 1.35f, w, -h * 1.35f, w, 0f)
        for (i in 8 downTo 0) g.lineTo(-w + (i / 8f) * 2f * w, (i % 2) * 3f)
        g.closePath()
        g.fs(g.radial(0f, -h * 0.5f, 0f, 0f, -h * 0.4f, w * 1.2f).addColorStop(0f, rgba(190, 225, 255, 0.42f * glow)).addColorStop(1f, rgba(120, 170, 255, 0.07f * glow)))
        g.fill()
        g.ss(rgba(200, 230, 255, 0.7f * glow)); g.lineWidth = 1.2f; g.stroke()
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x040A16)); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(160, 200, 255, 0.05f))
        for (i in 0 until 40) { val x = (i * 97.3f + s.t * 3f) % w; val y = (i * 211.7f + s.t * (4 + i % 5)) % h; g.fillRect(x, h - y, 1.2f, 1.2f) }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        pulse += dt * (if (s.sleepy > 0.5f) 1.1f else 2.4f + s.speed * 0.02f)
        val p = 0.5f + 0.5f * sin(pulse)
        val glow = clampF(1f - s.sleepy * 0.5f + s.alert * 0.4f, 0f, 1.4f)
        // 0.27.5: only the bell has a real (blurred) glow. The tentacles and arms each had one too, 15 a
        // frame covering 27% of a screen, and Jellyfish kept only 68% of the screen's pace on the A15.
        // Each now has a wider, fainter stroke under it instead, which reads as the same soft light.
        g.save(); g.noGlow()
        g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        val w = 24f * (1f + 0.14f * p)
        val h = 20f * (1f - 0.12f * p)
        val len = 8f + min(1f, s.speed / 60f) * 3f
        val tentacles = Array(7) { j ->
            val bx = -w + (j + 0.5f) / 7f * 2f * w
            Array(14) { k -> if (k == 0) RoamPt(bx, 2f) else RoamPt(bx * (1f - k * 0.02f) + sin(s.t * 2f + k * 0.55f + j) * k * 0.9f, 2f + k * len) }
        }
        val arms = SIDES.map { sd -> Array(9) { k -> if (k == 0) RoamPt(sd * 4f, 0f) else RoamPt(sd * 4f + sin(s.t * 1.7f + k * 0.8f + sd) * 4f, k * len * 0.8f) } }
        fun line(pts: Array<RoamPt>) { g.beginPath(); g.moveTo(pts[0].x, pts[0].y); for (k in 1 until pts.size) g.lineTo(pts[k].x, pts[k].y); g.stroke() }
        g.roundCap = true
        g.ss(rgba(140, 200, 255, 0.07f * glow)); g.lineWidth = 4f
        for (t in tentacles) line(t)
        g.ss(rgba(180, 160, 255, 0.10f * glow)); g.lineWidth = 6.5f
        for (a in arms) line(a)
        g.ss(rgba(190, 220, 255, 0.45f * glow)); g.lineWidth = 0.9f
        for (t in tentacles) line(t)
        g.ss(rgba(215, 170, 255, 0.55f * glow)); g.lineWidth = 2.2f
        for (a in arms) line(a)
        g.roundCap = false
        g.glow(rgba(140, 200, 255, 0.7f), 14f * glow)
        bell(g, w, h, glow)
        g.noGlow()
        g.ss(rgba(220, 170, 255, 0.5f * glow)); g.lineWidth = 1.2f
        for (k in 0 until 4) { val a = k / 4f * TAU + 0.4f; g.beginPath(); g.arc(cos(a) * 7f, -h * 0.55f + sin(a) * 3f, 3.2f); g.stroke() }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val p = 0.5f + 0.5f * sin(f.t * 2.4f)
        g.save(); g.glow(rgba(140, 200, 255, 0.7f), 14f); g.translate(FACE_CX, FACE_CY + 10f)
        val w = 120f * (1f + 0.05f * p); val h = 100f * (1f - 0.04f * p)
        g.ss(rgba(190, 220, 255, 0.35f)); g.lineWidth = 1f
        for (j in 0 until 11) { val bx = -w + (j + 0.5f) / 11f * 2f * w; g.beginPath(); g.moveTo(bx, 2f); for (k in 1 until 16) g.lineTo(bx + sin(f.t * 1.5f + k * 0.5f + j) * k * 1.4f, 2f + k * 18f); g.stroke() }
        bell(g, w, h, 1f)
        g.restore()
        g.save(); g.glow(rgba(160, 220, 255, 0.9f), 16f); g.fs(rgba(235, 248, 255, 0.95f))
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(FACE_CX + sd * 38f + f.lx(), FACE_CY - 40f, 8f, 10f * f.blink); g.fill() }
        g.ss(rgba(235, 248, 255, 0.9f)); g.lineWidth = 3f; g.roundCap = true
        g.beginPath(); g.moveTo(FACE_CX - 25f, FACE_CY - 8f); g.quadTo(FACE_CX, FACE_CY - 2f + f.mouth * 22f, FACE_CX + 25f, FACE_CY - 8f); g.stroke()
        g.restore()
    }
}

class ScarabArt : FormArt {
    private var dist = 0f

    private fun shell(g: Ctx, rx: Float, ry: Float, hd: Float, line: Boolean = true) {
        val sh = sin(hd * 1.3f) * 0.25f
        g.fs(g.linear(-rx, -ry, rx, ry).addColorStop(0f, rgb(0x163F33)).addColorStop(clampF(0.35f + sh, 0.05f, 0.9f), rgb(0x2F8E6A))
            .addColorStop(clampF(0.55f + sh, 0.1f, 0.95f), rgb(0xC9A54B)).addColorStop(1f, rgb(0x1A3A30)))
        g.beginPath(); g.ellipse(0f, 0f, rx, ry); g.fill()
        g.fs(rgba(255, 255, 240, 0.16f)); g.beginPath(); g.ellipse(-rx * 0.35f, -ry * 0.4f, rx * 0.22f, ry * 0.35f, -0.3f); g.fill()
        if (line) { g.ss(rgba(10, 20, 16, 0.65f)); g.lineWidth = 1f; g.beginPath(); g.moveTo(0f, -ry); g.lineTo(0f, ry); g.stroke() }
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x121313)); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(255, 255, 255, 0.025f))
        var y = 0f
        while (y < h) { g.fillRect(0f, y, w, 1f); y += 6f }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val moving = if (s.speed > 6f) 1f else 0f
        dist += s.speed * dt
        val ph = dist * 0.22f
        g.save(); g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        val tuck = s.sleepy
        g.ss(rgb(0x4A514C)); g.lineWidth = 1.8f; g.roundCap = true
        for (sd in SIDES) for (k in 0 until 3) {
            val sw = sin(ph + (if (k % 2 == 1) PIF else 0f) + (if (sd > 0) PIF else 0f)) * 0.38f * moving
            val base = (-0.9f + k * 0.85f) + sw
            val len = (11f + if (k == 2) 3f else 0f) * (1f - tuck * 0.6f)
            val bx = sd * 8f
            val by = -6f + k * 8f
            val kx = bx + sd * cos(base) * len
            val ky = by + sin(base) * len
            g.beginPath(); g.moveTo(bx, by); g.lineTo(kx, ky); g.lineTo(kx + sd * 5f * (1f - tuck), ky + (k - 1) * 6f); g.stroke()
        }
        val look = s.look
        val ha = if (look != null) clampF(wrapAngle(atan2(look.y - s.y, look.x - s.x) - s.hd), -0.5f, 0.5f) else 0f
        g.save(); g.translate(0f, -15f); g.rotate(ha)
        g.fs(rgb(0x1D2421)); g.beginPath(); g.ellipse(0f, -4f, 6f, 5f); g.fill()
        g.ss(rgb(0x7C6B35)); g.lineWidth = 1.4f
        val mo = if (s.pokeT > 0.2f) 3f else 0f
        for (sd in SIDES) {
            g.beginPath(); g.moveTo(sd * 2.5f, -8f); g.quadTo(sd * (6f + mo), -12f, sd * (2f - mo * 0.3f), -15f); g.stroke()
            g.beginPath(); g.moveTo(sd * 4f, -7f); g.lineTo(sd * 9f, -13f); g.stroke()
            g.fs(rgb(0x7C6B35)); g.dot(sd * 9.5f, -13.5f, 1.5f)
        }
        g.restore()
        g.fs(rgb(0x1E2A25)); g.beginPath(); g.ellipse(0f, -10f, 8.5f, 5.5f); g.fill()
        g.translate(0f, 4f); shell(g, 10f, 13f, s.hd)
        g.roundCap = false
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.ss(rgb(0x7C6B35)); g.lineWidth = 6f; g.roundCap = true; val m = f.mouth
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(sd * 10f, 104f); g.quadTo(sd * (26f + m * 20f), 120f, sd * (8f + m * 14f), 146f); g.stroke() }
        g.roundCap = false
        shell(g, 100f, 122f, 0.4f + f.t * 0.2f, line = false)
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0x0E1311)); g.beginPath(); g.ellipse(sd * 38f + lx, -26f, 13f, 17f * f.blink); g.fill()
            g.fs(rgba(255, 255, 240, 0.5f)); g.dot(sd * 38f + lx - 4f, -32f, 2.6f * f.blink)
        }
        g.restore()
    }
}

class DragonArt : FormArt {
    private val gold = rgb(0xD9B45E)
    private val ember = rgb(0xC2412D)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.radial(w / 2f, h * 0.5f, 50f, w / 2f, h * 0.5f, 640f).addColorStop(0f, rgb(0x2B1213)).addColorStop(1f, rgb(0x170909)))
        g.fillRect(0f, 0f, w, h)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val n = 34
        var pts = spine(s, n, 7f)
        val nm0 = normals(pts)
        val amp = 2f + min(1f, s.speed / 60f) * 5f
        pts = Array(n) { i -> val o = sin(s.t * 3.6f - i * 0.42f) * amp * (i.toFloat() / n) * (1f - s.sleepy); RoamPt(pts[i].x + nm0[i].x * o, pts[i].y + nm0[i].y * o) }
        pts = curlTo(s, pts, s.sleepy, 10f, 1.25f, 0.42f)
        val nm = normals(pts)
        fun wd(i: Int) = 7.5f * (1f - i.toFloat() / n) + 1f
        g.ss(gold); g.lineWidth = 1.3f
        for (sd in SIDES) {
            g.beginPath()
            for (i in 1 until n) g.lineTo(pts[i].x + nm[i].x * wd(i) * sd, pts[i].y + nm[i].y * wd(i) * sd)
            g.stroke()
        }
        g.lineWidth = 1f
        var i = 2
        while (i < n - 1) {
            val p = pts[i]; val q = nm[i]; val b = pts[i + 1]; val w = wd(i) * 0.7f
            g.beginPath(); g.moveTo(p.x + q.x * w, p.y + q.y * w); g.lineTo(b.x, b.y); g.lineTo(p.x - q.x * w, p.y - q.y * w); g.stroke()
            i += 2
        }
        for (li in intArrayOf(6, 17)) {
            val p = pts[li]; val q = nm[li]
            for (sd in SIDES) {
                val st = sin(s.t * 6f + li + sd) * 3f * min(1f, s.speed / 40f)
                val kx = p.x + q.x * sd * (wd(li) + 8f) + st
                val ky = p.y + q.y * sd * (wd(li) + 8f) + st
                g.beginPath(); g.moveTo(p.x + q.x * sd * wd(li), p.y + q.y * sd * wd(li)); g.lineTo(kx, ky); g.stroke()
                val base = atan2(q.y * sd, q.x * sd)
                for (c in floatArrayOf(-0.5f, 0f, 0.5f)) { g.beginPath(); g.moveTo(kx, ky); g.lineTo(kx + cos(base + c) * 4f, ky + sin(base + c) * 4f); g.stroke() }
            }
        }
        val hd = atan2(pts[0].y - pts[2].y, pts[0].x - pts[2].x)
        val hp = pts[0]
        g.save(); g.translate(hp.x, hp.y); g.rotate(hd)
        g.fs(rgb(0x2B1213)); g.lineWidth = 1.4f
        g.beginPath(); g.moveTo(16f, 0f); g.lineTo(6f, -8f); g.lineTo(-6f, -9f); g.lineTo(-10f, 0f); g.lineTo(-6f, 9f); g.lineTo(6f, 8f); g.closePath(); g.fill(); g.stroke()
        g.beginPath(); g.moveTo(-6f, -8f); g.lineTo(-17f, -13f); g.moveTo(-6f, 8f); g.lineTo(-17f, 13f); g.stroke()
        g.ss(rgba(217, 180, 94, 0.75f)); g.lineWidth = 1f
        for (sd in SIDES) {
            g.beginPath(); g.moveTo(10f, sd * 5f)
            for (k in 1..10) g.lineTo(10f - k * 4.5f, sd * (6f + k * 2.2f) + sin(s.t * 3f + k * 0.6f + sd) * k * 0.9f)
            g.stroke()
        }
        val shut = s.blink < 0.5f || s.sleepy > 0.6f
        g.fs(if (shut) gold else ember)
        for (sd in SIDES) { g.beginPath(); g.ellipse(2f, sd * 4.5f, 2.2f, if (shut) 0.5f else 1.4f); g.fill() }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.save(); g.translate(cx, cy); g.rotate(f.t * 0.15f)
        g.ss(gold); g.lineWidth = 1.3f
        for (r in floatArrayOf(150f, 168f)) { g.beginPath(); g.arc(0f, 0f, r); g.stroke() }
        for (i in 0 until 48) { val a = i / 48f * TAU; val a2 = a + 0.07f; g.beginPath(); g.moveTo(cos(a) * 152f, sin(a) * 152f); g.lineTo(cos(a2) * 159f, sin(a2) * 159f); g.lineTo(cos(a) * 166f, sin(a) * 166f); g.stroke() }
        g.restore()
        val lx = f.lx(div = 40f, lim = 5f)
        for (sd in intArrayOf(-1, 1)) {
            g.fs(gold); g.beginPath(); g.ellipse(cx + sd * 50f, cy - 26f, 22f, 11f * f.blink, sd * 0.22f); g.fill()
            g.fs(ember); g.beginPath(); g.ellipse(cx + sd * 50f + lx, cy - 26f, 2.6f, 9f * f.blink); g.fill()
        }
        g.ss(gold); g.lineWidth = 2.2f; g.roundCap = true; val m = f.mouth
        g.beginPath(); g.moveTo(cx - 46f, cy + 46f); g.quadTo(cx, cy + 50f + m * 28f, cx + 46f, cy + 46f); g.stroke()
        g.beginPath(); g.moveTo(cx - 46f, cy + 46f); g.quadTo(cx, cy + 44f - m * 4f, cx + 46f, cy + 46f); g.stroke()
        g.roundCap = false; g.lineWidth = 1f
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(cx + sd * 30f, cy + 20f); for (k in 1..14) g.lineTo(cx + sd * (30f + k * 7f), cy + 20f + k * 6f + sin(f.t * 2f + k * 0.5f) * k * 1.2f); g.stroke() }
    }
}

class KitsuneArt(private val r: Random) : FormArt {
    /** Three to nine tails, set for each critter: no two quite alike. */
    private val tails = 3 + r.nextInt(7)
    private class Ember(var x: Float, var y: Float, var a: Float, val vx: Float, val vy: Float)
    private val embers = ArrayList<Ember>()
    private var dist = 0f
    private val face = Facing()
    private fun glowC(a: Float) = rgba(255, 222, 170, a)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0x0D0F1E)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val moving = s.speed > 10f
        dist += s.speed * dt
        // 0.27.5: the tails glow by a wider, fainter ribbon under each, not a blur. A blurred glow on each
        // tail covered 17% of a screen a frame, and Kitsune kept only 71% of the screen's pace on the A15.
        g.save(); g.noGlow()
        val n = 16
        val pts0 = spine(s, n, 6f)
        val nm = normals(pts0)
        g.roundCap = true
        for (k in 0 until tails) {
            val spread = (k - (tails - 1) / 2f) * 0.35f
            var pts = Array(n) { i -> val o = spread * i * 2.2f + sin(s.t * 3f - i * 0.4f + k) * i * 0.5f; RoamPt(pts0[i].x + nm[i].x * o, pts0[i].y + nm[i].y * o) }
            pts = curlTo(s, pts, s.sleepy, 10f + k * 2f, 0.9f, 0.38f + k * 0.03f)
            // One tapered shape per tail, fading toward the tip (0.27.2: before, each tail was a dozen short
            // strokes with a glow each, over a hundred a frame, and it ran at 51 frames a second on the A15).
            val tn = normals(pts)
            fun half(i: Int) = max(0.8f, 9f * sin(PIF * (i.toFloat() / n - 0.1f)) + 0.8f) / 2f
            fun ribbon(extra: Float, base: Float, tip: Float) {
                g.fs(g.linear(pts[3].x, pts[3].y, pts[n - 1].x, pts[n - 1].y)
                    .addColorStop(0f, rgba(255, 200, 130, base)).addColorStop(1f, rgba(255, 200, 130, tip)))
                g.beginPath()
                for (i in 3 until n) { val w = half(i) + extra; if (i == 3) g.moveTo(pts[i].x + tn[i].x * w, pts[i].y + tn[i].y * w) else g.lineTo(pts[i].x + tn[i].x * w, pts[i].y + tn[i].y * w) }
                for (i in n - 1 downTo 3) { val w = half(i) + extra; g.lineTo(pts[i].x - tn[i].x * w, pts[i].y - tn[i].y * w) }
                g.closePath(); g.fill()
            }
            ribbon(6f, 0.10f, 0.03f) // the outer halo
            ribbon(2.5f, 0.18f, 0.05f) // the inner halo
            g.fs(g.linear(pts[3].x, pts[3].y, pts[n - 1].x, pts[n - 1].y)
                .addColorStop(0f, glowC(0.55f * (1f - 3f / n) + 0.1f)).addColorStop(1f, glowC(0.55f * (1f - (n - 1f) / n) + 0.1f)))
            g.beginPath()
            for (i in 3 until n) { val w = half(i); if (i == 3) g.moveTo(pts[i].x + tn[i].x * w, pts[i].y + tn[i].y * w) else g.lineTo(pts[i].x + tn[i].x * w, pts[i].y + tn[i].y * w) }
            for (i in n - 1 downTo 3) { val w = half(i); g.lineTo(pts[i].x - tn[i].x * w, pts[i].y - tn[i].y * w) }
            g.closePath(); g.fill()
            val tip = pts[n - 1]
            if (r.nextFloat() < dt * 3f) embers += Ember(tip.x, tip.y, 0.8f, (r.nextFloat() - 0.5f) * 10f, -12f - r.nextFloat() * 14f)
        }
        g.roundCap = false
        // The body keeps a real glow: it's small.
        g.glow(rgba(255, 200, 130, 0.85f), 16f)
        g.save(); g.translate(s.x, s.y); g.scale(f, 1f)
        val curl = s.sleepy
        val gait = if (moving) sin(dist * 0.16f) else 0f
        g.fs(glowC(0.9f))
        g.beginPath(); g.ellipse(-2f, lerpF(0f, 3f, curl), lerpF(20f, 13f, curl), lerpF(9f, 11f, curl)); g.fill()
        if (curl < 0.7f) {
            g.ss(glowC(0.9f)); g.lineWidth = 3f; g.roundCap = true
            for ((x, ph) in listOf(-14f to 0f, -10f to PIF, 10f to PIF, 14f to 0f)) {
                val sw = gait * cos(ph) * 7f
                g.beginPath(); g.moveTo(x, 4f); g.lineTo(x + sw, 18f - abs(sw) * 0.2f); g.stroke()
            }
            g.roundCap = false
        }
        val look = s.look
        val ha = if (look != null) clampF(atan2(look.y - s.y, (look.x - s.x) * f) * 0.4f, -0.4f, 0.4f) else 0f
        g.save(); g.translate(lerpF(20f, 12f, curl), lerpF(-8f, 2f, curl)); g.rotate(ha)
        g.fs(glowC(0.95f))
        g.beginPath(); g.moveTo(-6f, -4f); g.lineTo(-3f, -17f); g.lineTo(2f, -6f); g.lineTo(5f, -16f); g.lineTo(8f, -4f); g.lineTo(17f, 1f); g.lineTo(6f, 6f); g.lineTo(-7f, 4f); g.closePath(); g.fill()
        g.noGlow(); g.fs(rgb(0x0D0F1E))
        if (curl < 0.6f && s.blink > 0.5f) { g.beginPath(); g.ellipse(5f, -1f, 2.2f, 1f, -0.3f); g.fill() } else g.fillRect(3f, -1.2f, 4f, 0.9f)
        g.restore(); g.restore()
        // Embers: a soft dot under a bright speck, no glow (0.27.2: a glow on every ember added thirty more a frame).
        g.noGlow()
        val it = embers.iterator()
        while (it.hasNext()) {
            val e = it.next(); e.x += e.vx * dt; e.y += e.vy * dt; e.a -= dt * 0.7f
            if (e.a <= 0f) { it.remove(); continue }
            val cx = e.x + 0.8f; val cy = e.y + 0.8f
            g.fs(g.radial(cx, cy, 0f, cx, cy, 4.5f).addColorStop(0f, rgba(255, 200, 130, 0.6f * e.a)).addColorStop(1f, rgba(255, 200, 130, 0f)))
            g.dot(cx, cy, 4.5f)
            g.fs(glowC(e.a)); g.fillRect(e.x, e.y, 1.6f, 1.6f)
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.save(); g.glow(rgba(255, 200, 130, 0.85f), 22f)
        g.roundCap = true
        for (k in 0 until tails) {
            val a = -PIF / 2f + (k - (tails - 1) / 2f) * (2.4f / maxOf(1, tails - 1)) + sin(f.t * 1.2f + k) * 0.05f
            g.ss(glowC(0.35f)); g.lineWidth = 22f
            g.beginPath(); g.moveTo(cx, cy + 20f); g.quadTo(cx + cos(a) * 120f + sin(f.t + k) * 12f, cy + 20f + sin(a) * 120f, cx + cos(a) * 210f, cy + 20f + sin(a) * 210f); g.stroke()
        }
        g.roundCap = false
        g.fs(glowC(0.95f))
        g.beginPath(); g.moveTo(cx - 96f, cy - 120f); g.lineTo(cx - 40f, cy - 70f); g.lineTo(cx + 40f, cy - 70f); g.lineTo(cx + 96f, cy - 120f); g.lineTo(cx + 92f, cy - 20f)
        g.quadTo(cx + 60f, cy + 60f, cx, cy + 96f); g.quadTo(cx - 60f, cy + 60f, cx - 92f, cy - 20f); g.closePath(); g.fill()
        g.noGlow(); g.fs(rgb(0x0D0F1E))
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sd * 40f + f.lx(), cy - 14f, 15f, 5f * f.blink, sd * 0.35f); g.fill() }
        g.beginPath(); g.ellipse(cx, cy + 50f, 10f + f.mouth * 4f, 1.5f + f.mouth * 9f); g.fill()
        g.restore()
    }
}

class AbyssArt : FormArt {
    private fun lightC(a: Float) = rgba(110, 242, 218, a)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0x010305)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val dim = 1f - s.sleepy * 0.8f
        val n = 40
        var pts = spine(s, n, 7f)
        val nm0 = normals(pts)
        val amp = 1.5f + min(1f, s.speed / 60f) * 4f
        pts = Array(n) { i -> val o = sin(s.t * 2.2f - i * 0.3f) * amp * (i.toFloat() / n); RoamPt(pts[i].x + nm0[i].x * o, pts[i].y + nm0[i].y * o) }
        val nm = normals(pts)
        fun wd(i: Int) = 15f * sin(PIF * (i + 2f) / (n + 2f)).pow(0.7f)
        g.beginPath()
        for (i in 0 until n) g.lineTo(pts[i].x + nm[i].x * wd(i), pts[i].y + nm[i].y * wd(i))
        for (i in n - 1 downTo 0) g.lineTo(pts[i].x - nm[i].x * wd(i), pts[i].y - nm[i].y * wd(i))
        g.closePath(); g.fs(rgba(16, 34, 38, 0.55f)); g.fill()
        g.save(); g.glow(lightC(0.9f), 8f)
        var i = 2
        while (i < n - 2) {
            val wave = 0.5f + 0.5f * sin(s.t * 3f - i * 0.35f)
            val a = (0.15f + 0.7f * wave) * dim * (1f - i.toFloat() / n * 0.5f)
            g.fs(lightC(a))
            for (sd in SIDES) g.dot(pts[i].x + nm[i].x * wd(i) * 0.75f * sd, pts[i].y + nm[i].y * wd(i) * 0.75f * sd, 1.6f)
            i += 2
        }
        val hp = pts[0]
        val hd = atan2(pts[0].y - pts[2].y, pts[0].x - pts[2].x)
        val la = lookAngle(s, hp.x, hp.y, hd)
        val bob = sin(s.t * 1.8f) * 4f
        val lx = hp.x + cos(la) * (34f + s.alert * 10f) + bob
        val ly = hp.y + sin(la) * (34f + s.alert * 10f) - 18f + bob
        g.noGlow()
        g.ss(lightC(0.25f * dim)); g.lineWidth = 1f
        g.beginPath(); g.moveTo(hp.x + cos(hd) * 6f, hp.y + sin(hd) * 6f); g.quadTo(hp.x + cos(hd) * 10f, hp.y - 26f, lx, ly); g.stroke()
        g.fs(g.radial(lx, ly, 0f, lx, ly, 40f).addColorStop(0f, lightC(0.35f * dim)).addColorStop(1f, lightC(0f)))
        g.dot(lx, ly, 40f)
        g.glow(lightC(0.9f), 14f); g.fs(rgba(220, 255, 248, 0.95f * dim)); g.dot(lx, ly, 3.2f)
        if (s.alert > 0.2f || s.look != null) {
            g.glow(lightC(0.9f), 6f)
            g.fs(rgba(200, 250, 240, 0.7f * max(s.alert, 0.4f) * s.blink))
            for (sd in SIDES) g.dot(hp.x + nm[0].x * 6f * sd, hp.y + nm[0].y * 6f * sd, 1.8f)
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY + 10f
        val lx = cx + sin(f.t * 0.9f) * 10f; val ly = cy - 170f + sin(f.t * 1.6f) * 6f
        g.fs(g.radial(lx, ly, 0f, lx, ly + 120f, 320f).addColorStop(0f, lightC(0.20f)).addColorStop(1f, lightC(0f))); g.dot(lx, ly + 120f, 320f)
        g.ss(lightC(0.3f)); g.lineWidth = 1f; g.beginPath(); g.moveTo(cx, cy - 70f); g.quadTo(cx - 20f, ly - 30f, lx, ly); g.stroke()
        g.save(); g.glow(lightC(0.9f), 18f); g.fs(rgba(220, 255, 248, 0.95f)); g.dot(lx, ly, 6f)
        val px = f.lx()
        for (sd in intArrayOf(-1, 1)) {
            g.glow(lightC(0.9f), 10f); g.fs(rgba(200, 250, 240, 0.85f)); g.beginPath(); g.ellipse(cx + sd * 54f, cy - 14f, 20f, 13f * f.blink, sd * -0.1f); g.fill()
            g.noGlow(); g.fs(rgb(0x010305)); g.beginPath(); g.ellipse(cx + sd * 54f + px, cy - 14f, 6f, 9f * f.blink); g.fill()
        }
        g.glow(lightC(0.9f), 8f); g.fs(lightC(0.85f)); val m = f.mouth
        for (i in 0..12) { val u = i / 12f; val x = cx - 80f + u * 160f; val arc = sin(PIF * u); g.dot(x, cy + 54f - arc * 6f, 2f); g.dot(x, cy + 58f + arc * (6f + m * 34f), 2f) }
        g.restore()
    }
}

