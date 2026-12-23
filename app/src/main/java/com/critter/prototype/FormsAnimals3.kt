package com.critter.prototype

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

// The fourth row of the canvas: W Tortoise, X Snow leopard, Y Seahorse, Z Axolotl, AA Firefly swarm,
// AB Griffin, AC Will-o'-the-wisp, AD Clockwork beetle, AE Storm cloud.

private val SIDES3 = intArrayOf(-1, 1)

class TortoiseArt : FormArt {
    private var dist = 0f
    private var headOut = 1f
    private val shellC = rgb(0x6B5A3E)
    private val scute = rgb(0x3F3424)
    private val skin = rgb(0x8C8061)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0xCFC6B4)); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(90, 75, 55, 0.06f))
        for (i in 0 until 60) g.dot((i * 61.7f) % w, (i * 113.3f) % h, 1f + (i % 3))
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val moving = s.speed > 4f
        dist += s.speed * dt
        headOut = lerpF(headOut, if (s.sleepy > 0.5f || s.alert > 0.85f) 0f else 1f, clampF(dt * 3f, 0f, 1f))
        g.save(); g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        g.fs(skin)
        for ((sx, sy, o) in listOf(Triple(-1f, -1f, 0f), Triple(1f, -1f, PIF), Triple(-1f, 1f, PIF), Triple(1f, 1f, 0f))) {
            val sw = if (moving) sin(dist * 0.12f + o) * 0.45f else 0f
            g.save(); g.translate(sx * 15f, sy * 12f); g.rotate(sx * (0.9f + sw) * (if (sy < 0f) 1f else -1f))
            g.beginPath(); g.ellipse(0f, sy * 5f * headOut + sy * 2f, 4.5f, 6f * (0.5f + headOut * 0.5f)); g.fill()
            g.restore()
        }
        g.beginPath(); g.moveTo(-2f, 18f); g.lineTo(0f, 24f * (0.6f + headOut * 0.4f)); g.lineTo(2f, 18f); g.fill()
        val look = s.look
        val hx = if (look != null) clampF(wrapAngle(atan2(look.y - s.y, look.x - s.x) - s.hd) * 4f, -4f, 4f) else 0f
        g.beginPath(); g.ellipse(hx * headOut, -22f * (0.55f + headOut * 0.45f) - 2f, 6f, 7.5f); g.fill()
        if (headOut > 0.6f) { g.fs(if (s.blink > 0.5f) rgb(0x1F1A12) else skin); for (sd in SIDES3) g.dot(hx + sd * 3.6f, -25f, 1.1f) }
        g.fs(shellC); g.beginPath(); g.ellipse(0f, 0f, 18f, 21f); g.fill()
        g.fs(rgba(255, 240, 210, 0.10f)); g.beginPath(); g.ellipse(-5f, -7f, 7f, 9f, -0.3f); g.fill()
        g.ss(scute); g.lineWidth = 19f * 0.06f
        val r = 19f
        for ((cx, cy) in listOf(0f to 0f, 0f to -0.55f, 0f to 0.55f, -0.5f to -0.27f, 0.5f to -0.27f, -0.5f to 0.27f, 0.5f to 0.27f)) {
            g.beginPath()
            for (k in 0 until 6) { val a = k / 6f * TAU; g.lineTo((cx + cos(a) * 0.27f) * r, (cy + sin(a) * 0.27f) * r * 1.1f) }
            g.closePath(); g.stroke()
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY + 10f)
        g.fs(shellC); g.beginPath(); g.ellipse(0f, 150f, 190f, 90f, 0f, PIF, TAU); g.closePath(); g.fill()
        g.fs(skin); g.beginPath(); g.ellipse(0f, -10f, 100f, 116f); g.fill()
        g.ss(rgba(60, 50, 35, 0.25f)); g.lineWidth = 2f
        for (k in 0 until 6) { g.beginPath(); g.moveTo(-70f + k * 28f, 80f); g.lineTo(-60f + k * 24f, 100f); g.stroke() }
        val lx = f.lx(div = 60f, lim = 3f)
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0x1F1A12)); g.beginPath(); g.ellipse(sd * 44f + lx, -36f, 10f, 10f * f.blink); g.fill()
            g.fs(skin); g.beginPath(); g.ellipse(sd * 44f, -48f + (1f - f.blink) * 8f, 16f, 6f, 0f, 0f, PIF); g.closePath(); g.fill()
        }
        g.fs(rgb(0x3A3022)); g.beginPath(); g.moveTo(-40f, 40f); g.quadTo(0f, 30f, 40f, 40f); g.quadTo(0f, 54f + f.mouth * 26f, -40f, 40f); g.fill()
        g.restore()
    }
}

class SnowLeopardArt(private val r: Random) : FormArt {
    private class Flake(var x: Float, var y: Float, val s: Float, val v: Float)
    private val flakes = List(40) { Flake(r.nextFloat() * ROAM_WIDTH, r.nextFloat() * 844f, 0.6f + r.nextFloat() * 1.4f, 8f + r.nextFloat() * 14f) }
    private var dist = 0f
    private val face = Facing()
    private val fur = rgb(0xCDD0CF)
    private val dark = rgb(0x4A4E52)
    private val belly = rgb(0xEEF0EF)

    private fun rosette(g: Ctx, x: Float, y: Float, rad: Float) { g.ss(dark); g.lineWidth = rad * 0.45f; g.beginPath(); g.arc(x, y, rad, 0.3f, 5.6f); g.stroke() }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0xE7EAED)); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(255, 255, 255, 0.95f))
        for (f in flakes) {
            f.y += f.v * 0.016f; f.x += sin(s.t + f.y * 0.02f) * 0.06f
            if (f.y > h) { f.y = -4f; f.x = r.nextFloat() * w }
            g.dot(f.x, f.y, f.s)
        }
        g.fs(rgba(150, 160, 170, 0.12f))
        for (f in flakes.take(20)) g.dot((f.x * 1.7f) % w, (f.y * 1.3f) % h, f.s * 0.8f)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val moving = s.speed > 8f
        val run = s.speed > 100f
        dist += s.speed * dt
        g.save(); g.translate(s.x, s.y); g.scale(f * 1.15f, 1.15f)
        val curl = s.sleepy
        val crouch = if (s.pose == RoamPose.Watch || s.pose == RoamPose.Sniff) 4f else 0f
        val ph = dist * (if (run) 0.1f else 0.13f)
        if (curl > 0.5f) {
            g.fs(fur); g.beginPath(); g.ellipse(0f, 6f, 24f, 12f); g.fill()
            g.ss(fur); g.lineWidth = 8f; g.roundCap = true; g.beginPath(); g.arc(0f, 6f, 24f, 0.2f, 2.6f); g.stroke(); g.roundCap = false
            rosette(g, -8f, 2f, 3f); rosette(g, 4f, 6f, 2.6f); rosette(g, -14f, 10f, 2.4f)
            g.fs(fur); g.beginPath(); g.ellipse(18f, 4f, 9f, 7f); g.fill(); g.fs(dark); g.fillRect(17f, 4f, 5f, 0.9f)
        } else {
            g.ss(fur); g.roundCap = true
            val tw = sin(s.t * 1.6f) * 0.3f
            g.lineWidth = 7f; g.beginPath(); g.moveTo(-20f, -2f + crouch); g.quadTo(-44f, 2f + tw * 10f, -46f, -16f + tw * 16f); g.stroke()
            g.lineWidth = 3.6f
            for ((x, o) in listOf(-14f to 0f, -9f to (if (run) PIF * 0.2f else PIF), 11f to PIF, 15f to (if (run) PIF * 1.2f else 0f))) {
                val sw = if (moving) sin(ph + o) * (if (run) 10f else 6f) else 0f
                g.beginPath(); g.moveTo(x, 4f + crouch); g.lineTo(x + sw * 0.6f, 13f); g.lineTo(x + sw, 21f); g.stroke()
            }
            g.roundCap = false
            g.fs(fur); g.beginPath(); g.ellipse(0f, -2f + crouch, 23f, 9.5f - crouch * 0.3f); g.fill()
            g.fs(belly); g.beginPath(); g.ellipse(2f, 4f + crouch, 16f, 4f); g.fill()
            for ((x, y, rad) in listOf(Triple(-14f, -5f, 2.6f), Triple(-6f, -7f, 2.8f), Triple(3f, -6f, 2.6f), Triple(11f, -6f, 2.4f), Triple(-10f, 1f, 2.2f), Triple(6f, 0f, 2.2f))) rosette(g, x, y + crouch, rad)
            val look = s.look
            val ha = if (look != null) clampF(atan2(look.y - s.y, (look.x - s.x) * f) * 0.4f, -0.35f, 0.35f) else 0f
            g.save(); g.translate(22f, -6f + crouch); g.rotate(ha)
            g.fs(fur); g.beginPath(); g.ellipse(2f, 0f, 8.5f, 7f); g.fill()
            g.beginPath(); g.ellipse(8f, 2f, 5f, 4f); g.fill()
            for (ex in floatArrayOf(-2f, 3f)) g.dot(ex, -6f, 2.6f)
            g.fs(dark); g.dot(11.5f, 1.5f, 1.2f)
            g.fs(if (s.blink > 0.5f) rgb(0x8FA39A) else fur); g.beginPath(); g.ellipse(5f, -1.5f, 1.8f, 1.2f); g.fill()
            g.restore()
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.fs(fur)
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(sd * 60f, -90f); g.quadTo(sd * 110f, -150f, sd * 118f, -70f); g.closePath(); g.fill() }
        g.beginPath(); g.ellipse(0f, 0f, 130f, 118f); g.fill()
        g.fs(belly); g.beginPath(); g.ellipse(0f, 54f, 66f, 50f); g.fill()
        for ((x, y, r) in listOf(Triple(-70f, -50f, 10f), Triple(70f, -50f, 10f), Triple(-40f, -80f, 8f), Triple(40f, -80f, 8f), Triple(0f, -92f, 7f), Triple(-96f, 0f, 9f), Triple(96f, 0f, 9f))) rosette(g, x, y, r)
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0x8FA39A)); g.beginPath(); g.ellipse(sd * 44f, -14f, 17f, 12f * f.blink, sd * 0.15f); g.fill()
            g.fs(rgb(0x121416)); g.beginPath(); g.ellipse(sd * 44f + lx, -14f, 4f, 10f * f.blink); g.fill()
        }
        g.fs(dark); g.beginPath(); g.moveTo(-12f, 24f); g.lineTo(12f, 24f); g.lineTo(0f, 36f); g.closePath(); g.fill()
        g.ss(dark); g.lineWidth = 3f; g.roundCap = true
        g.beginPath(); g.moveTo(0f, 36f); g.lineTo(0f, 46f); g.moveTo(-24f, 52f); g.quadTo(-10f, 56f, 0f, 46f); g.quadTo(10f, 56f, 24f, 52f); g.stroke(); g.roundCap = false
        if (f.mouth > 0.1f) { g.fs(rgb(0x6E4B4E)); g.beginPath(); g.ellipse(0f, 58f + f.mouth * 6f, 14f, 3f + f.mouth * 12f); g.fill() }
        g.restore()
    }
}

class SeahorseArt(private val r: Random) : FormArt {
    private class Mote(val x: Float, var y: Float, val s: Float, val v: Float)
    private val motes = List(50) { Mote(r.nextFloat() * ROAM_WIDTH, r.nextFloat() * 844f, 0.5f + r.nextFloat(), 3f + r.nextFloat() * 6f) }
    private val face = Facing()
    private val och = rgb(0xD99A55)
    private val ridge = rgba(120, 70, 30, 0.55f)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.linear(0f, 0f, 0f, h).addColorStop(0f, rgb(0x0F2E3B)).addColorStop(1f, rgb(0x081A23))); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(200, 230, 235, 0.25f))
        for (m in motes) { m.y -= m.v * 0.016f; if (m.y < 0f) m.y = h; g.fillRect(m.x + sin(s.t * 0.5f + m.y * 0.01f) * 6f, m.y, m.s, m.s) }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val finP = s.t * 30f
        val tailCurl = if (s.sleepy > 0.5f) 1f else 0.35f + sin(s.t) * 0.1f
        val snout = if (s.pokeT > 0.3f) 1.5f else 0f
        g.save(); g.translate(s.x, s.y + sin(s.t * 1.4f) * 3f); g.scale(f * 1.1f, 1.1f); g.rotate(clampF(s.vx * f / 400f, -0.15f, 0.25f))
        g.fs(och)
        g.beginPath(); g.moveTo(2f, -26f); g.quadTo(12f, -22f, 10f, -12f); g.quadTo(14f, 2f, 6f, 12f); g.quadTo(2f, 18f, -2f, 16f); g.quadTo(-6f, 4f, -4f, -8f); g.quadTo(-6f, -20f, 2f, -26f); g.fill()
        g.ss(och); g.roundCap = true
        var x = 1f
        var y = 15f
        var a = PIF / 2f
        for (k in 0 until 12) {
            val nx = x + cos(a + 0.14f + tailCurl * 0.28f) * (3.4f - k * 0.15f)
            val ny = y + sin(a + 0.14f + tailCurl * 0.28f) * (3.4f - k * 0.15f)
            a += 0.14f + tailCurl * 0.28f
            g.lineWidth = 5f - k * 0.3f
            g.beginPath(); g.moveTo(x, y); g.lineTo(nx, ny); g.stroke()
            x = nx; y = ny
        }
        g.roundCap = false
        g.ss(ridge); g.lineWidth = 1f
        for (k in 0 until 6) { g.beginPath(); g.moveTo(-3f + k * 0.3f, -14f + k * 5f); g.lineTo(7f + k * 0.1f, -14f + k * 5f); g.stroke() }
        g.fs(rgba(245, 215, 170, 0.6f))
        g.beginPath(); g.moveTo(-4f, -6f); g.lineTo(-11f - sin(finP) * 2f, -10f); g.lineTo(-12f + sin(finP + 1f) * 2f, -2f); g.lineTo(-11f - sin(finP + 2f) * 2f, 5f); g.lineTo(-4f, 4f); g.closePath(); g.fill()
        g.fs(och)
        g.beginPath(); g.moveTo(6f, -24f); g.quadTo(14f, -26f, 22f, -22f + snout); g.lineTo(22f, -19f - snout); g.quadTo(14f, -17f, 8f, -17f); g.closePath(); g.fill()
        g.beginPath(); g.moveTo(0f, -27f); g.lineTo(2f, -33f); g.lineTo(5f, -27f); g.fill()
        g.fs(if (s.blink > 0.5f && s.sleepy < 0.6f) rgb(0x1B120B) else och); g.dot(8f, -22f, 1.4f)
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX - 25f, FACE_CY + 30f); g.scale(5.2f, 5.2f)
        val finP = f.t * 12f; val snout = f.mouth * 2.5f; val tailCurl = 0.6f + sin(f.t) * 0.05f
        g.fs(och)
        g.beginPath(); g.moveTo(2f, -26f); g.quadTo(12f, -22f, 10f, -12f); g.quadTo(14f, 2f, 6f, 12f); g.quadTo(2f, 18f, -2f, 16f); g.quadTo(-6f, 4f, -4f, -8f); g.quadTo(-6f, -20f, 2f, -26f); g.fill()
        g.ss(och); g.roundCap = true
        var x = 1f; var y = 15f; var a = PIF / 2f
        for (k in 0 until 12) { a += 0.14f + tailCurl * 0.28f; val nx = x + cos(a) * (3.4f - k * 0.15f); val ny = y + sin(a) * (3.4f - k * 0.15f); g.lineWidth = 5f - k * 0.3f; g.beginPath(); g.moveTo(x, y); g.lineTo(nx, ny); g.stroke(); x = nx; y = ny }
        g.roundCap = false
        g.ss(ridge); g.lineWidth = 0.4f
        for (k in 0 until 6) { g.beginPath(); g.moveTo(-3f + k * 0.3f, -14f + k * 5f); g.lineTo(7f + k * 0.1f, -14f + k * 5f); g.stroke() }
        g.fs(rgba(245, 215, 170, 0.6f))
        g.beginPath(); g.moveTo(-4f, -6f); g.lineTo(-11f - sin(finP) * 2f, -10f); g.lineTo(-12f + sin(finP + 1f) * 2f, -2f); g.lineTo(-11f - sin(finP + 2f) * 2f, 5f); g.lineTo(-4f, 4f); g.closePath(); g.fill()
        g.fs(och)
        g.beginPath(); g.moveTo(6f, -24f); g.quadTo(14f, -26f, 22f, -22f + snout); g.lineTo(22f, -19f - snout); g.quadTo(14f, -17f, 8f, -17f); g.closePath(); g.fill()
        g.beginPath(); g.moveTo(0f, -27f); g.lineTo(2f, -33f); g.lineTo(5f, -27f); g.fill()
        g.fs(rgb(0xF6E3C6)); g.dot(8f, -22f, 2.5f)
        g.fs(rgb(0x1B120B)); g.beginPath(); g.ellipse(8f + f.lx(div = 200f, lim = 0.8f), -22f, 1.35f, 1.35f * f.blink); g.fill()
        g.restore()
    }
}

class AxolotlArt : FormArt {
    private var dist = 0f
    private val skin = rgb(0xE8D6CF)
    private val gill = rgb(0xC24F65)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x1D2226)); g.fillRect(0f, 0f, w, h)
        g.ss(rgba(160, 190, 180, 0.06f)); g.lineWidth = 6f
        for (i in 0 until 6) { g.beginPath(); g.moveTo(30f + i * 70f, h); g.quadTo(10f + i * 70f + sin(s.t * 0.6f + i) * 20f, h - 200f, 40f + i * 70f, h - 330f - i * 20f); g.stroke() }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val moving = s.speed > 6f
        dist += s.speed * dt
        val n = 16
        var pts = spine(s, n, 4.4f)
        val nm0 = normals(pts)
        pts = Array(n) { i -> val o = sin(s.t * (if (moving) 7f else 1.5f) - i * 0.5f) * (1f + (if (moving) 3f else 0f)) * (i.toFloat() / n); RoamPt(pts[i].x + nm0[i].x * o, pts[i].y + nm0[i].y * o) }
        val nm = normals(pts)
        fun wd(i: Int) = if (i < 4) 9f + i * 0.3f else 8f * (1f - (i - 4).toFloat() / (n - 3)) + 1.2f
        g.fs(rgba(232, 214, 207, 0.5f))
        g.beginPath()
        for (i in 6 until n) { val w = wd(i) + 5f * sin(PIF * (i - 6) / (n - 6)); g.lineTo(pts[i].x + nm[i].x * w, pts[i].y + nm[i].y * w) }
        for (i in n - 1 downTo 6) { val w = wd(i) + 5f * sin(PIF * (i - 6) / (n - 6)); g.lineTo(pts[i].x - nm[i].x * w, pts[i].y - nm[i].y * w) }
        g.fill()
        g.ss(skin); g.lineWidth = 3f; g.roundCap = true
        for (li in intArrayOf(4, 9)) for (sd in SIDES3) {
            val sw = if (moving) sin(dist * 0.15f + li + (if (sd > 0) PIF else 0f)) * 0.5f else 0.2f
            val p = pts[li]; val q = nm[li]
            val a = atan2(q.y * sd, q.x * sd) + sw * (if (li == 4) -1f else 1f)
            g.beginPath(); g.moveTo(p.x + q.x * sd * 6f, p.y + q.y * sd * 6f); g.lineTo(p.x + q.x * sd * 6f + cos(a) * 9f, p.y + q.y * sd * 6f + sin(a) * 9f); g.stroke()
        }
        g.roundCap = false
        g.fs(skin)
        g.beginPath()
        for (i in 0 until n) g.lineTo(pts[i].x + nm[i].x * wd(i), pts[i].y + nm[i].y * wd(i))
        for (i in n - 1 downTo 0) g.lineTo(pts[i].x - nm[i].x * wd(i), pts[i].y - nm[i].y * wd(i))
        g.closePath(); g.fill()
        g.fs(rgba(140, 110, 105, 0.25f))
        var i = 3
        while (i < n - 2) { g.dot(pts[i].x + nm[i].x * 2f, pts[i].y + nm[i].y * 2f, 1.4f); i += 3 }
        val hp = pts[0]
        val hd = atan2(pts[0].y - pts[2].y, pts[0].x - pts[2].x)
        g.save(); g.translate(hp.x, hp.y); g.rotate(hd)
        g.fs(skin); g.beginPath(); g.ellipse(2f, 0f, 9f, 11f); g.fill()
        g.ss(gill); g.lineWidth = 2.2f
        for (sd in SIDES3) for (k in 0 until 3) {
            val a = sd * (1.9f + k * 0.38f) + sin(s.t * 3f + k + sd) * 0.12f * (1f + s.alert)
            g.beginPath(); g.moveTo(-3f, sd * 8f); g.lineTo(-3f + cos(a) * 12f, sd * 8f + sin(a) * 12f); g.stroke()
            for (j in 1 until 4) {
                val fx = -3f + cos(a) * j * 3.5f
                val fy = sd * 8f + sin(a) * j * 3.5f
                g.beginPath(); g.moveTo(fx, fy); g.lineTo(fx - sin(a) * 2.5f, fy + cos(a) * 2.5f); g.stroke()
            }
        }
        g.fs(if (s.blink > 0.5f && s.sleepy < 0.6f) rgb(0x2A1E22) else skin)
        for (sd in SIDES3) g.dot(5f, sd * 6f, 1.4f)
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.ss(gill); g.roundCap = true
        for (sd in intArrayOf(-1, 1)) for (k in 0 until 3) {
            val a = -PIF / 2f + sd * (0.75f + k * 0.42f) + sin(f.t * 2f + k) * 0.05f
            val bx = sd * 110f; val by = -20f
            g.lineWidth = 8f; g.beginPath(); g.moveTo(bx, by); g.lineTo(bx + cos(a) * 70f, by + sin(a) * 70f); g.stroke()
            g.lineWidth = 4f
            for (j in 1 until 5) {
                val fx = bx + cos(a) * j * 14f; val fy = by + sin(a) * j * 14f
                g.beginPath(); g.moveTo(fx, fy); g.lineTo(fx + cos(a + 1.3f) * 12f, fy + sin(a + 1.3f) * 12f); g.stroke()
                g.beginPath(); g.moveTo(fx, fy); g.lineTo(fx + cos(a - 1.3f) * 12f, fy + sin(a - 1.3f) * 12f); g.stroke()
            }
        }
        g.roundCap = false
        g.fs(skin); g.beginPath(); g.ellipse(0f, 10f, 130f, 104f); g.fill()
        val lx = f.lx()
        g.fs(rgb(0x2A1E22)); for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(sd * 66f + lx, -6f, 9f, 9f * f.blink); g.fill() }
        val m = f.mouth
        g.ss(rgb(0x7A5A5A)); g.lineWidth = 3f; g.beginPath(); g.moveTo(-82f, 30f); g.quadTo(0f, 74f + m * 10f, 82f, 30f); g.stroke()
        if (m > 0.1f) { g.fs(rgba(122, 70, 80, 0.8f)); g.beginPath(); g.moveTo(-50f, 46f); g.quadTo(0f, 70f + m * 30f, 50f, 46f); g.quadTo(0f, 62f, -50f, 46f); g.fill() }
        g.restore()
    }
}

class FirefliesArt(r: Random) : FormArt {
    private class Fly(val ox: Float, val oy: Float, val ph: Float, val k: Float) {
        var x = Float.NaN
        var y = 0f
        var vx = 0f
        var vy = 0f
    }
    private val flies = List(26) { Fly((r.nextFloat() - 0.5f) * 60f, (r.nextFloat() - 0.5f) * 50f, r.nextFloat() * TAU, 2f + r.nextFloat() * 3f) }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x0D130F)); g.fillRect(0f, 0f, w, h)
        g.fs(rgb(0x070B08))
        g.beginPath(); g.moveTo(0f, h)
        var x = 0f
        while (x <= w) { g.lineTo(x, h - 120f - abs(sin(x * 0.11f)) * 30f - sin(x * 0.033f + 1f) * 14f); x += 6f }
        g.lineTo(w, h); g.closePath(); g.fill()
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val wave = s.t * (if (s.sleepy > 0.5f) 0.6f else 1.6f)
        g.save(); g.additive = true
        for (f in flies) {
            val spread = (1f + s.alert * 0.6f) * (1f - s.sleepy * 0.6f)
            val tx = s.x + f.ox * spread + sin(s.t * 0.9f + f.ph) * 14f
            val ty = s.y + f.oy * spread + cos(s.t * 0.7f + f.ph * 1.3f) * 12f
            if (f.x.isNaN()) { f.x = tx; f.y = ty }
            f.vx += ((tx - f.x) * f.k - f.vx * 1.6f) * dt
            f.vy += ((ty - f.y) * f.k - f.vy * 1.6f) * dt
            f.x += f.vx * dt; f.y += f.vy * dt
            val sync = max(0f, sin(wave - hypot(f.ox, f.oy) * 0.05f + (if (s.sleepy > 0.5f) f.ph else 0f)))
            val a = clampF(0.15f + sync * 0.85f + s.alert * 0.3f, 0f, 1f) * (1f - s.sleepy * 0.5f)
            g.fs(g.radial(f.x, f.y, 0f, f.x, f.y, 10f).addColorStop(0f, rgba(230, 240, 140, a * 0.55f)).addColorStop(1f, rgba(230, 240, 140, 0f)))
            g.dot(f.x, f.y, 10f)
            g.fs(rgba(250, 255, 200, a)); g.fillRect(f.x - 1f, f.y - 1f, 2f, 2f)
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.additive = true
        val n = 26
        for (i in 0 until n) {
            val fx: Float; val fy: Float
            val ph = i * 1.7f
            if (i < 8) { val sd = if (i < 4) -1f else 1f; val a = ph + f.t * 0.5f; val r = 8f + (i % 4) * 3f; fx = FACE_CX + sd * 52f + cos(a) * r + f.lx(); fy = FACE_CY - 40f + sin(a) * r * f.blink }
            else { val u = (i - 8) / (n - 9f); fx = FACE_CX - 70f + u * 140f; fy = FACE_CY + 40f + sin(PIF * u) * (8f + f.mouth * 34f) * (if (i % 2 == 1) 1f else -0.3f) }
            val a = 0.8f + 0.2f * sin(f.t * 3f + i)
            g.fs(g.radial(fx, fy, 0f, fx, fy, 12f).addColorStop(0f, rgba(230, 240, 140, a * 0.55f)).addColorStop(1f, rgba(230, 240, 140, 0f)))
            g.dot(fx, fy, 12f)
            g.fs(rgba(250, 255, 200, a)); g.fillRect(fx - 1.5f, fy - 1.5f, 3f, 3f)
        }
        g.restore()
    }
}

class GriffinArt : FormArt {
    private var dist = 0f
    private var flapP = 0f
    private val face = Facing()
    private val bronze = rgb(0x6B4A2A)
    private val gold = rgb(0xC9A456)
    private val light = rgb(0xE4DCC8)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(light); g.fillRect(0f, 0f, w, h)
        g.ss(rgba(107, 74, 42, 0.10f)); g.lineWidth = 1f
        for (i in 0 until 4) { g.beginPath(); g.arc(w / 2f, h * 0.5f, 150f + i * 70f); g.stroke() }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val flying = s.speed > 75f
        val moving = s.speed > 8f
        dist += s.speed * dt
        flapP += dt * (if (flying) 8f else 0f)
        g.save(); g.translate(s.x, s.y); g.scale(f * 1.2f, 1.2f)
        val ph = dist * 0.13f
        val sl = s.sleepy
        g.fs(bronze); g.ss(bronze); g.roundCap = true
        g.lineWidth = 2.4f
        val tailY = sin(s.t * 2f) * 3f
        g.beginPath(); g.moveTo(-18f, -2f); g.quadTo(-34f, -6f, -36f, -18f + tailY); g.stroke()
        g.beginPath(); g.ellipse(-37f, -19f + tailY, 3f, 4f); g.fill()
        if (!flying && sl < 0.5f) {
            g.lineWidth = 3.2f
            for ((x, o) in listOf(-14f to 0f, -10f to PIF, 9f to PIF, 13f to 0f)) {
                val sw = if (moving) sin(ph + o) * 6f else 0f
                g.beginPath(); g.moveTo(x, 4f); g.lineTo(x + sw * 0.5f, 12f); g.lineTo(x + sw, 19f); g.stroke()
            }
        }
        g.roundCap = false
        g.beginPath(); g.ellipse(-4f, if (sl > 0.5f) 6f else 0f, 20f, 9f); g.fill()
        val fl = if (flying) sin(flapP) else -0.2f - sl * 0.3f
        g.fs(gold)
        g.beginPath(); g.moveTo(6f, -6f); g.quadTo(-4f, -10f - fl * 26f, -26f, -16f - fl * 32f); g.lineTo(-22f, -10f - fl * 24f); g.lineTo(-28f, -8f - fl * 18f); g.lineTo(-20f, -4f - fl * 12f); g.quadTo(-8f, -2f, 2f, -1f); g.closePath(); g.fill()
        val look = s.look
        val ha = if (look != null) clampF(atan2(look.y - s.y, (look.x - s.x) * f) * 0.4f, -0.4f, 0.4f) else 0f
        g.save(); g.translate(16f, if (sl > 0.5f) 2f else -9f); g.rotate(ha)
        g.fs(bronze); g.beginPath(); g.ellipse(0f, 0f, 7f, 6.5f); g.fill()
        g.beginPath(); g.moveTo(-5f, -4f); g.lineTo(-10f, -10f); g.lineTo(-2f, -6f); g.fill()
        g.fs(gold); g.beginPath(); g.moveTo(5f, -3f); g.quadTo(13f, -3f, 13f, 4f); g.lineTo(6f, 2f); g.closePath(); g.fill()
        g.fs(if (s.blink > 0.5f && sl < 0.6f) light else bronze); g.dot(2f, -1.5f, 1.4f)
        g.restore(); g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.fs(gold)
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(sd * 70f, 20f); g.quadTo(sd * 180f, -40f, sd * 170f, -180f); g.quadTo(sd * 150f, -60f, sd * 60f, -40f); g.closePath(); g.fill() }
        g.fs(bronze); g.beginPath(); g.ellipse(0f, 0f, 100f, 112f); g.fill()
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(sd * 40f, -90f); g.lineTo(sd * 70f, -150f); g.lineTo(sd * 72f, -80f); g.fill() }
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) {
            g.fs(gold); g.beginPath(); g.ellipse(sd * 40f, -30f, 15f, 10f * f.blink, sd * -0.2f); g.fill()
            g.fs(rgb(0x20150B)); g.dot(sd * 40f + lx, -30f, 5f * f.blink)
        }
        val m = f.mouth
        g.fs(gold); g.beginPath(); g.moveTo(-26f, 0f); g.lineTo(26f, 0f); g.quadTo(10f, 50f, 0f, 70f - m * 10f); g.quadTo(-10f, 50f, -26f, 0f); g.fill()
        g.fs(rgb(0xA4823F)); g.beginPath(); g.moveTo(-16f, 30f + m * 10f); g.lineTo(16f, 30f + m * 10f); g.lineTo(0f, 62f + m * 22f); g.closePath(); g.fill()
        g.restore()
    }
}

class WispArt(private val r: Random) : FormArt {
    private var split = 0f
    private var splitT = 4f
    private var sp = 0f
    private fun c(a: Float) = rgba(150, 240, 215, a)

    private fun flame(g: Ctx, x: Float, y: Float, rad: Float, a: Float, t: Float, ph: Float) {
        g.fs(g.radial(x, y, 0f, x, y, rad * 3.2f).addColorStop(0f, c(0.5f * a)).addColorStop(1f, c(0f)))
        g.dot(x, y, rad * 3.2f)
        g.fs(rgba(225, 255, 245, 0.9f * a))
        val fl = sin(t * 13f + ph) * 0.15f + sin(t * 7.3f + ph) * 0.1f
        g.beginPath(); g.moveTo(x, y - rad * (2f + fl)); g.quadTo(x + rad * 1.1f, y - rad * 0.2f, x, y + rad); g.quadTo(x - rad * 1.1f, y - rad * 0.2f, x, y - rad * (2f + fl)); g.fill()
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x0A100F)); g.fillRect(0f, 0f, w, h)
        for (i in 0 until 5) {
            g.fs(rgba(140, 170, 160, 0.035f))
            val y = 260f + i * 110f + sin(s.t * 0.2f + i) * 20f
            g.beginPath(); g.ellipse((s.t * (6f + i * 2f) + i * 140f) % (w + 300f) - 150f, y, 180f, 26f); g.fill()
        }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        splitT -= dt
        if (splitT <= 0f) { split = if (split > 0.5f) 0f else 1f; splitT = if (split > 0.5f) 2f + r.nextFloat() * 2f else 6f + r.nextFloat() * 8f }
        sp = lerpF(sp, if (s.sleepy > 0.5f) 0f else split, clampF(dt * 2f, 0f, 1f))
        g.save(); g.additive = true
        val a = clampF((1f - s.sleepy * 0.6f) * (0.85f + s.alert * 0.3f), 0f, 1f)
        val tr = spine(s, 10, 9f)
        for (i in 1 until tr.size) { g.fs(c(0.12f * (1f - i / 10f) * a)); g.dot(tr[i].x, tr[i].y, 4f * (1f - i / 12f)) }
        val rad = 7f * (1f - s.sleepy * 0.3f)
        if (sp > 0.02f) {
            for (k in 0 until 3) { val an = s.t * 1.4f + k * 2.09f; flame(g, s.x + cos(an) * 30f * sp, s.y + sin(an) * 22f * sp, rad * 0.7f, a, s.t, k * 2f) }
        } else {
            flame(g, s.x, s.y, rad, a, s.t, 0f)
        }
        g.additive = false
        if (sp < 0.3f && s.sleepy < 0.6f) {
            g.fs(rgba(10, 30, 28, 0.7f * s.blink * (1f - sp * 3f)))
            val ea = lookAngle(s, s.x, s.y, s.hd)
            for (sd in SIDES3) g.dot(s.x + cos(ea) * 1.5f + sd * 2.6f, s.y - 2f + sin(ea) * 1.5f, 1.1f)
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.additive = true
        flame(g, FACE_CX, FACE_CY + 40f, 64f, 1f, f.t, 0f)
        g.additive = false
        g.fs(rgba(10, 30, 28, 0.85f))
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(FACE_CX + sd * 26f + lx, FACE_CY, 9f, 13f * f.blink); g.fill() }
        g.beginPath(); g.ellipse(FACE_CX, FACE_CY + 50f, 12f + f.mouth * 4f, 3f + f.mouth * 14f); g.fill()
        g.restore()
    }
}

class ClockworkArt : FormArt {
    private var dist = 0f
    private var tick = 0f
    private var key = 0f
    private val brass = rgb(0xB8893F)
    private val copper = rgb(0x8A5A33)
    private val steel = rgb(0x8C8F91)
    private val dark = rgb(0x1A1410)

    private fun gear(g: Ctx, x: Float, y: Float, rad: Float, teeth: Int, a: Float, col: Int) {
        g.save(); g.translate(x, y); g.rotate(a); g.fs(col); g.beginPath()
        for (i in 0 until teeth * 2) { val rr = if (i % 2 == 1) rad else rad * 0.78f; val aa = i.toFloat() / (teeth * 2) * TAU; g.lineTo(cos(aa) * rr, sin(aa) * rr) }
        g.closePath(); g.fill(); g.fs(dark); g.dot(0f, 0f, rad * 0.28f); g.restore()
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x1C1612)); g.fillRect(0f, 0f, w, h)
        g.ss(rgba(184, 137, 63, 0.06f)); g.lineWidth = 1f
        var x = 0f
        while (x < w) { g.beginPath(); g.moveTo(x, 0f); g.lineTo(x, h); g.stroke(); x += 26f }
        var y = 0f
        while (y < h) { g.beginPath(); g.moveTo(0f, y); g.lineTo(w, y); g.stroke(); y += 26f }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val moving = s.speed > 6f
        dist += s.speed * dt
        tick += dt
        val per = if (s.sleepy > 0.5f) 1f else 4f
        val step = floor(tick * per) / per
        key += dt * (if (moving) 3f else 0.5f)
        g.save(); g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        g.ss(steel); g.lineWidth = 1.6f
        val ph = (dist * 0.25f).toInt() % 2
        for (sd in SIDES3) for (k in 0 until 3) {
            val up = (k + (if (sd > 0) 1 else 0) + ph) % 2
            val bx = sd * 9f
            val by = -6f + k * 8f
            val ang = (-0.7f + k * 0.7f) + (if (moving) (if (up == 1) 0.25f else -0.25f) else 0f)
            val kx = bx + sd * cos(ang) * 11f
            val ky = by + sin(ang) * 11f
            g.beginPath(); g.moveTo(bx, by); g.lineTo(kx, ky); g.lineTo(kx + sd * 4f, ky + (k - 1) * 5f); g.stroke()
            g.fs(brass); g.dot(kx, ky, 1.3f)
        }
        g.fs(copper); g.beginPath(); g.ellipse(0f, -14f, 7f, 5f); g.fill()
        g.fs(if (s.blink > 0.5f && s.sleepy < 0.6f) rgb(0xF2C76B) else rgb(0x5A4022))
        for (sd in SIDES3) g.dot(sd * 3.5f, -16f, 1.6f)
        g.fs(brass); g.beginPath(); g.ellipse(0f, 3f, 11f, 14f); g.fill()
        val open = 0.25f + s.alert * 0.3f
        gear(g, -2f, 2f, 5.5f, 8, step * 0.8f, rgb(0xD9B062)); gear(g, 4f, 8f, 3.6f, 6, -step * 1.2f, rgb(0xA6783A))
        for (sd in SIDES3) {
            g.save(); g.translate(sd * 0.5f, -9f); g.rotate(sd * open * 0.4f)
            g.fs(brass); g.beginPath(); g.ellipse(sd * 5.5f, 12f, 5.8f, 13f); g.fill()
            g.ss(rgba(40, 25, 10, 0.6f)); g.lineWidth = 0.8f; g.beginPath(); g.arc(sd * 5.5f, 12f, 3f); g.stroke()
            g.restore()
        }
        g.save(); g.translate(0f, 18f); g.rotate(key)
        g.ss(steel); g.lineWidth = 1.6f; g.beginPath(); g.moveTo(-5f, 0f); g.lineTo(5f, 0f); g.stroke()
        g.fs(steel); for (sd in SIDES3) g.dot(sd * 5f, 0f, 2f)
        g.restore()
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.fs(brass); g.dot(0f, 0f, 130f)
        g.ss(copper); g.lineWidth = 6f; g.beginPath(); g.arc(0f, 0f, 122f); g.stroke()
        g.ss(rgba(40, 25, 10, 0.5f)); g.lineWidth = 3f
        for (i in 0 until 12) { val a = i / 12f * TAU; g.beginPath(); g.moveTo(cos(a) * 106f, sin(a) * 106f); g.lineTo(cos(a) * 116f, sin(a) * 116f); g.stroke() }
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) {
            g.fs(steel); g.dot(sd * 46f, -24f, 24f)
            g.fs(dark); g.dot(sd * 46f, -24f, 18f)
            g.fs(rgb(0xF2C76B)); g.beginPath(); g.ellipse(sd * 46f + lx, -24f, 8f, 8f * f.blink); g.fill()
            g.ss(rgba(242, 199, 107, 0.4f)); g.lineWidth = 1.5f; g.beginPath(); g.arc(sd * 46f, -24f, 13f); g.stroke()
        }
        val m = f.mouth; val mh = 8f + m * 26f
        g.fs(dark); g.fillRect(-48f, 52f - mh / 2f, 96f, mh)
        gear(g, -26f, 52f, 10f + m * 4f, 10, f.t * 4f, rgb(0xD9B062)); gear(g, 0f, 52f, 9f + m * 3f, 9, -f.t * 4.4f, rgb(0xA6783A)); gear(g, 26f, 52f, 10f + m * 4f, 10, f.t * 4f, rgb(0xD9B062))
        g.restore()
    }
}

class StormCloudArt(private val r: Random) : FormArt {
    private class Puff(val ox: Float, val oy: Float, val rad: Float, val ph: Float)
    private val puffs = List(7) { i -> Puff((i - 3) * 9f + (r.nextFloat() - 0.5f) * 6f, (r.nextFloat() - 0.5f) * 8f + abs(i - 3) * 1.5f, 12f + r.nextFloat() * 8f - abs(i - 3) * 1.5f, r.nextFloat() * TAU) }
    private class Drop(val x: Float, var y: Float, val v: Float)
    private val drops = ArrayList<Drop>()
    private var flash = 0f
    private var bolt: List<RoamPt>? = null

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.linear(0f, 0f, 0f, h).addColorStop(0f, rgb(0xC3CBD4)).addColorStop(1f, rgb(0xAEB8C3))); g.fillRect(0f, 0f, w, h)
        if (flash > 0f) { g.fs(rgba(255, 255, 255, flash * 0.25f)); g.fillRect(0f, 0f, w, h) }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val mist = s.sleepy
        if ((s.pokeT > 0.97f || s.alert > 0.95f) && flash <= 0f) {
            flash = 1f
            var x = 0f
            var y = 10f
            bolt = List(6) { x += (r.nextFloat() - 0.5f) * 14f; y += 8f + r.nextFloat() * 6f; RoamPt(x, y) }
        }
        flash = max(0f, flash - dt * 3f)
        val cx = s.x
        val cy = s.y
        if (mist < 0.5f && r.nextFloat() < dt * (6f + s.alert * 20f)) drops += Drop(cx + (r.nextFloat() - 0.5f) * 50f, cy + 14f, 160f + r.nextFloat() * 80f)
        g.ss(rgba(80, 95, 115, 0.45f)); g.lineWidth = 1.2f
        val it = drops.iterator()
        while (it.hasNext()) {
            val d = it.next(); d.y += d.v * dt
            if (d.y > cy + 140f) { it.remove(); continue }
            g.beginPath(); g.moveTo(d.x, d.y); g.lineTo(d.x - 1f, d.y + 7f); g.stroke()
        }
        val b = bolt
        if (b != null && flash > 0.3f) {
            g.ss(rgba(255, 250, 220, flash)); g.lineWidth = 2f
            g.beginPath(); g.moveTo(cx, cy + 6f); for (p in b) g.lineTo(cx + p.x, cy + p.y); g.stroke()
        }
        for (pf in puffs) {
            val wob = sin(s.t * 1.1f + pf.ph) * 1.5f
            val px = cx + pf.ox * (1f + mist * 0.8f)
            val py = cy + (pf.oy + wob) * (1f - mist * 0.4f)
            val rad = pf.rad * (1f - mist * 0.35f)
            val inner = if (flash > 0f) flash * 0.6f else 0f
            g.fs(g.radial(px, py - rad * 0.4f, rad * 0.2f, px, py, rad)
                .addColorStop(0f, rgba(lerpF(110f, 250f, inner).toInt(), lerpF(122f, 245f, inner).toInt(), lerpF(140f, 220f, inner).toInt(), 0.95f * (1f - mist * 0.6f)))
                .addColorStop(1f, rgba(70, 82, 100, 0.9f * (1f - mist * 0.6f))))
            g.dot(px, py, rad)
        }
        if (mist < 0.6f) {
            val ea = lookAngle(s, cx, cy, s.hd)
            g.fs(rgba(235, 240, 250, 0.9f * s.blink))
            for (sd in SIDES3) { g.beginPath(); g.ellipse(cx + cos(ea) * 3f + sd * 8f, cy - 2f, 2.2f, 3f * s.blink); g.fill() }
        }
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY - 10f; val sc = 4.2f
        val flick = if (f.mouth > 0.85f && sin(f.t * 31f) > 0.6f) 0.6f else 0f
        for (pf in puffs) {
            val wob = sin(f.t * 1.1f + pf.ph) * 1.5f
            val px = cx + pf.ox * sc; val py = cy + (pf.oy + wob) * sc; val rad = pf.rad * sc
            g.fs(g.radial(px, py - rad * 0.4f, rad * 0.2f, px, py, rad)
                .addColorStop(0f, rgba(lerpF(110f, 250f, flick).toInt(), lerpF(122f, 245f, flick).toInt(), lerpF(140f, 220f, flick).toInt(), 0.95f))
                .addColorStop(1f, rgba(70, 82, 100, 0.9f)))
            g.dot(px, py, rad)
        }
        g.fs(rgba(235, 240, 250, 0.9f))
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sd * 32f + f.lx(), cy - 10f, 8.8f, 12f * f.blink); g.fill() }
        g.fs(rgba(40, 48, 60, 0.9f)); g.beginPath(); g.ellipse(cx, cy + 34f, 16f + f.mouth * 6f, 3f + f.mouth * 14f); g.fill()
    }
}

