package com.critter.prototype

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The six abstract forms from the canvas: A Ink, B Swarm, C Mercury, D Kinetic, E Shadow, F Contour.
// Ported from the sketches; the talking faces aren't here (the simple face talks for now).

class InkArt : FormArt {
    private val ink = rgb(0x171615)
    private val paper = rgb(0xE8E3D8)
    private val seal = rgb(0xB8361F)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(paper); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val n = 30
        val pts = spine(s, n, 6.5f)
        val curl = s.sleepy
        val nx = -sin(s.hd)
        val ny = cos(s.hd)
        for (i in 0 until n) {
            val a = s.hd + PIF + i * 0.5f
            val r = 3f + i * 0.95f
            val br = sin(s.t * 1.6f - i * 0.35f) * 1.2f * (1f - curl)
            pts[i] = RoamPt(lerpF(pts[i].x + nx * br, s.x + cos(a) * r, curl), lerpF(pts[i].y + ny * br, s.y + sin(a) * r, curl))
        }
        g.ss(ink); g.roundCap = true
        for (i in 0 until n - 2) {
            val p0 = pts[i]; val p1 = pts[i + 1]; val p2 = pts[i + 2]
            val f = i.toFloat() / (n - 2)
            g.lineWidth = max(0.8f, 10.5f * (1f - f).pow(1.4f) + wobble(s.t + i, 2f) * 0.6f)
            g.beginPath()
            g.moveTo((p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
            g.quadTo(p1.x, p1.y, (p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            g.stroke()
        }
        g.fs(ink); g.dot(s.x, s.y, 6.8f + s.alert * 1.5f)
        val ea = lookAngle(s, s.x, s.y, s.hd)
        val ex = s.x + cos(ea) * 3.2f
        val ey = s.y + sin(ea) * 3.2f
        if (s.sleepy > 0.6f || s.blink < 0.5f) {
            g.ss(paper); g.lineWidth = 1.4f; g.beginPath(); g.moveTo(ex - 2.4f, ey); g.lineTo(ex + 2.4f, ey); g.stroke()
        } else {
            g.fs(seal); g.dot(ex, ey, 2.3f)
        }
        if (s.pokeT > 0f) {
            g.fs(fade(ink, s.pokeT * 0.8f))
            for (i in 0 until 5) {
                val a = i * 1.3f + 0.4f
                val d = 14f + (1f - s.pokeT) * 18f
                g.dot(s.x + cos(a) * d, s.y + sin(a) * d, 1.6f - i * 0.2f)
            }
        }
        g.roundCap = false
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.fs(ink)
        for (sx in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sx * 52f + f.lx(), cy - 34f, 8.5f, 24f * f.blink, sx * 0.08f); g.fill() }
        val m = f.mouth; val w = 54f; val my = cy + 52f
        g.beginPath(); g.moveTo(cx - w, my); g.quadTo(cx, my + 10f + m * 46f, cx + w, my); g.quadTo(cx, my + 4f + m * 8f, cx - w, my); g.fill()
        g.ss(ink); g.lineWidth = 3f; g.roundCap = true
        g.beginPath(); g.moveTo(cx - w - 6f, my - 4f); g.lineTo(cx - w + 2f, my + 1f); g.stroke(); g.roundCap = false
        g.fs(seal); g.fillRect(cx + 96f, cy + 104f, 20f, 20f)
    }
}

class SwarmArt(r: Random) : FormArt {
    private class P(var x: Float, var y: Float, val lx: Float, val ly: Float, val k: Float, val b: Float, val s: Float, val ph: Float) {
        var vx = 0f
        var vy = 0f
    }

    private val ps = List(260) {
        val along = r.nextFloat() * 2f - 1f
        val gs = (r.nextFloat() + r.nextFloat() + r.nextFloat() - 1.5f) / 1.5f
        P(-70f, 300f, along * 30f - (if (along < 0f) along * along * 14f else 0f), gs * 12f * (1f - abs(along) * 0.45f),
            5f + r.nextFloat() * 9f, 0.35f + r.nextFloat() * 0.65f, if (r.nextFloat() < 0.08f) 2.2f else 1.3f, r.nextFloat() * TAU)
    }
    private var started = false

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0x0A0C11)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        if (!started) { for (p in ps) { p.x = s.x; p.y = s.y }; started = true }
        val c = cos(s.hd)
        val sn = sin(s.hd)
        val tight = 1f - s.sleepy * 0.45f + s.alert * 0.15f
        for (p in ps) {
            val wig = (2.2f + s.alert * 4f) * (1f - s.sleepy * 0.7f)
            val lx = p.lx * tight + sin(s.t * 2.1f + p.ph) * wig
            val ly = p.ly * tight + cos(s.t * 1.7f + p.ph * 1.3f) * wig
            val tx = s.x + lx * c - ly * sn
            val ty = s.y + lx * sn + ly * c
            p.vx += ((tx - p.x) * p.k - p.vx * sqrt(p.k) * 1.6f) * dt
            p.vy += ((ty - p.y) * p.k - p.vy * sqrt(p.k) * 1.6f) * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            val fl = 0.75f + 0.25f * sin(s.t * 6f + p.ph * 3f)
            g.fs(rgba(214, 226, 255, p.b * fl))
            g.fillRect(p.x, p.y, p.s, p.s)
        }
        val a = (if (s.sleepy > 0.6f) 0.25f else 1f) * s.blink
        g.fs(rgba(255, 255, 255, a))
        for (sd in intArrayOf(-1, 1)) g.dot(s.x + c * 22f - sn * 6f * sd, s.y + sn * 22f + c * 6f * sd, 2f)
    }

    private val faceDots: List<FloatArray> by lazy {
        val fr = Random(3)
        List(260) {
            val r = fr.nextFloat()
            when {
                r < 0.3f -> { val a = fr.nextFloat() * TAU; val q = kotlin.math.sqrt(fr.nextFloat()); floatArrayOf(-56f + cos(a) * 15f * q, -34f + sin(a) * 26f * q, 0f, fr.nextFloat() * TAU) }
                r < 0.6f -> { val a = fr.nextFloat() * TAU; val q = kotlin.math.sqrt(fr.nextFloat()); floatArrayOf(56f + cos(a) * 15f * q, -34f + sin(a) * 26f * q, 0f, fr.nextFloat() * TAU) }
                else -> floatArrayOf(fr.nextFloat(), if (fr.nextFloat() < 0.5f) -1f else 1f, 1f, fr.nextFloat() * TAU)
            }
        }
    }

    override fun face(g: Ctx, f: FaceFrame) {
        for (d in faceDots) {
            val x: Float; val y: Float
            if (d[2] == 1f) { val u = d[0]; val half = sin(PIF * u); x = -62f + u * 124f; y = 54f + (if (d[1] < 0f) -f.mouth * 8f else f.mouth * 38f + 3f) * half + sin(d[3]) * 1.5f }
            else { x = d[0] + f.lx(); y = -34f + (d[1] + 34f) * f.blink }
            val fl = 0.75f + 0.25f * sin(f.t * 6f + d[3] * 3f)
            g.fs(rgba(214, 226, 255, (0.6f + 0.4f * ((d[3] / TAU))) * fl))
            g.fillRect(FACE_CX + x + sin(f.t * 2f + d[3]) * 1.2f, FACE_CY + y + cos(f.t * 1.7f + d[3]) * 1.2f, 2.6f, 2.6f)
        }
    }
}

class MercuryArt : FormArt {
    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0x000000)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val cx = s.x
        val cy = s.y
        val big = 30f * (1f - s.sleepy * 0.18f)
        // One silver gradient for every part, so the drops run together into one body.
        val silver = g.linear(0f, cy - big * 1.2f, 0f, cy + big * 1.2f)
            .addColorStop(0f, rgb(0xE9ECF0)).addColorStop(0.45f, rgb(0x9AA1AA)).addColorStop(0.55f, rgb(0x5D646D)).addColorStop(1f, rgb(0xC2C8CF))
        g.fs(silver)
        val st = min(1f, s.speed / 160f)
        g.beginPath()
        g.ellipse(cx, cy + s.sleepy * 6f, big * (1f + st * 0.35f + s.sleepy * 0.3f), big * (1f - st * 0.22f - s.sleepy * 0.25f), s.hd * (1f - s.sleepy))
        g.fill()
        val drops = floatArrayOf(18f, 14f, 11f, 8f, 6f)
        var idx = s.hist.size - 1
        var acc = 0f
        for (d in drops.indices) {
            val gap = 8f + d * 5f
            while (idx > 0 && acc < gap) { acc += hypot(s.hist[idx].x - s.hist[idx - 1].x, s.hist[idx].y - s.hist[idx - 1].y); idx-- }
            acc = 0f
            val hp = s.hist[max(0, idx)]
            val pull = clampF(clampF(1f - s.speed / 40f, 0f, 1f) * 0.75f + s.sleepy * 0.4f, 0f, 1f)
            g.dot(lerpF(hp.x, cx, pull), lerpF(hp.y, cy, pull), drops[d])
        }
        val look = s.look
        if (look != null) {
            val a = kotlin.math.atan2(look.y - cy, look.x - cx)
            val reach = big + 10f + s.alert * 26f
            g.dot(cx + cos(a) * reach, cy + sin(a) * reach, 12f + s.alert * 5f)
        }
        if (s.pokeT > 0f) g.dot(cx + cos(s.hd) * (big + 22f * s.pokeT), cy + sin(s.hd) * (big + 22f * s.pokeT), 9f * s.pokeT)
        g.fs(g.radial(cx - big * 0.35f, cy - big * 0.45f, 0f, cx - big * 0.35f, cy - big * 0.45f, big * 0.55f).addColorStop(0f, rgba(255, 255, 255, 0.9f)).addColorStop(1f, rgba(255, 255, 255, 0f)))
        g.dot(cx - big * 0.35f, cy - big * 0.45f, big * 0.55f)
        g.fs(rgb(0x05070A))
        val ea = lookAngle(s, cx, cy, s.hd)
        val open = (if (s.sleepy > 0.6f) 0.15f else 1f) * s.blink
        val ox = cx + cos(ea) * 9f
        val oy = cy + sin(ea) * 9f
        for (sd in intArrayOf(-1, 1)) {
            g.beginPath(); g.ellipse(ox - sin(ea) * 8f * sd, oy + cos(ea) * 8f * sd, 2.6f, 5.5f * open, ea); g.fill()
        }
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY; val big = 118f
        g.fs(g.linear(0f, cy - big * 1.2f, 0f, cy + big * 1.2f).addColorStop(0f, rgb(0xE9ECF0)).addColorStop(0.45f, rgb(0x9AA1AA)).addColorStop(0.55f, rgb(0x5D646D)).addColorStop(1f, rgb(0xC2C8CF)))
        g.dot(cx, cy, big)
        g.fs(g.radial(cx - big * 0.35f, cy - big * 0.45f, 0f, cx - big * 0.35f, cy - big * 0.45f, big * 0.55f).addColorStop(0f, rgba(255, 255, 255, 0.9f)).addColorStop(1f, rgba(255, 255, 255, 0f)))
        g.dot(cx - big * 0.35f, cy - big * 0.45f, big * 0.55f)
        g.fs(rgb(0x05070A))
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sd * 42f + f.lx(), cy - 30f, 8.8f, 18.7f * f.blink); g.fill() }
        g.beginPath(); g.ellipse(cx, cy + 48f, 28f + f.mouth * 6f, 2.5f + f.mouth * 16f); g.fill()
    }
}

class KineticArt : FormArt {
    private val inkC = rgb(0x151515)
    private val orange = rgb(0xFF5A1F)
    private var dist = 0f
    private var ring = 0f
    private var ringX = 0f
    private var ringY = 0f

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0xE7E5E0)); g.fillRect(0f, 0f, w, h)
        g.ss(rgba(21, 21, 21, 0.07f)); g.lineWidth = 1f
        var y = 24f
        while (y < h) { g.beginPath(); g.moveTo(0f, y); g.lineTo(w, y); g.stroke(); y += 24f }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        dist += s.speed * dt
        val hop = dist * 0.055f
        val moving = if (s.speed > 10f) 1f else 0f
        val lift = abs(sin(hop)) * 9f * moving
        val land = if (moving > 0f) 1f - abs(sin(hop)) else 0f
        val cx = s.x
        val cy = s.y - lift
        if (s.pokeT > 0.98f) { ring = 1f; ringX = s.x + cos(s.hd) * 30f; ringY = s.y + sin(s.hd) * 30f }
        if (ring > 0f) {
            g.ss(orange); g.lineWidth = 2f; g.alpha = ring
            g.beginPath(); g.arc(ringX, ringY, 8f + (1f - ring) * 40f); g.stroke()
            g.alpha = 1f; ring -= dt * 1.6f
        }
        g.fs(rgba(0, 0, 0, 0.12f))
        g.beginPath(); g.ellipse(s.x + 5f, s.y + 9f, 26f * (1f - lift / 40f), 13f, s.hd); g.fill()
        g.save(); g.translate(cx, cy); g.rotate(s.hd)
        val sq = 1f + land * 0.16f * moving
        val sl = s.sleepy
        val bw = lerpF(46f, 30f, sl) * sq
        val bh = lerpF(24f, 30f, sl) / sq
        g.fs(inkC)
        val rr = bh / 2f
        g.beginPath()
        g.moveTo(-bw / 2f + rr, -bh / 2f); g.lineTo(bw / 2f - rr, -bh / 2f)
        g.arc(bw / 2f - rr, 0f, rr, -1.571f, 1.571f)
        g.lineTo(-bw / 2f + rr, bh / 2f)
        g.arc(-bw / 2f + rr, 0f, rr, 1.571f, 4.712f)
        g.fill()
        val hr = (15f + s.alert * 2f) * (1f - sl * 0.25f)
        g.dot(bw / 2f - 2f - sl * 10f, 0f, hr)
        val look = s.look
        val ea = if (look != null) kotlin.math.atan2(look.y - s.y, look.x - s.x) - s.hd else 0f
        val ex = bw / 2f - 2f - sl * 10f + cos(ea) * 6f
        val ey = sin(ea) * 6f
        g.fs(orange)
        if (sl > 0.6f || s.blink < 0.5f) g.fillRect(ex - 4f, ey - 1f, 8f, 2f) else g.dot(ex, ey, 3.6f)
        if (s.alert > 0.3f) {
            g.ss(orange); g.lineWidth = 2f
            for (a in floatArrayOf(-0.5f, 0f, 0.5f)) {
                g.beginPath(); g.moveTo(bw / 2f + 16f + cos(a) * 6f, sin(a) * 22f); g.lineTo(bw / 2f + 24f + cos(a) * 6f, sin(a) * 28f); g.stroke()
            }
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.fs(inkC); g.dot(0f, 0f, 118f)
        g.fs(rgb(0xE7E5E0)); val eh = 40f * f.blink
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.roundRect(sd * 36f - 9f + f.lx(), -40f - eh / 2f + 10f, 18f, eh, 9f); g.fill() }
        g.fs(orange); val mh = 6f + f.mouth * 30f
        g.beginPath(); g.roundRect(-35f, 34f - mh / 2f, 70f, mh, 3f); g.fill()
        g.restore()
    }
}

class ShadowArt(private val r: Random) : FormArt {
    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x17181B)); g.fillRect(0f, 0f, w, h)
        val big = 64f
        var y = 11f
        while (y < h) {
            var x = 11f
            while (x < w) {
                val dx = x - s.x
                val dy = y - s.y
                val d = hypot(dx, dy)
                val push = max(0f, 1f - d / (big * 1.5f))
                val px = x + (if (d > 0f) dx / d else 0f) * push * 14f
                val py = y + (if (d > 0f) dy / d else 0f) * push * 14f
                g.fs(rgba(255, 255, 255, 0.085f * (1f - push * 0.9f)))
                g.fillRect(px - 0.75f, py - 0.75f, 1.5f, 1.5f)
                x += 22f
            }
            y += 22f
        }
        g.fs(rgba(255, 255, 255, 0.03f))
        for (i in 0 until 160) g.fillRect(r.nextFloat() * w, r.nextFloat() * h, 1f, 1f)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val big = 64f
        val st = min(1f, s.speed / 150f)
        val idx = s.hist.size - 1
        for (k in 3 downTo 0) {
            val hp = s.hist[max(0, idx - k * 9)]
            val rad = big * (0.55f + (3 - k) * 0.15f)
            g.fs(g.radial(hp.x, hp.y, 0f, hp.x, hp.y, rad).addColorStop(0f, rgba(4, 4, 5, 0.55f)).addColorStop(0.6f, rgba(4, 4, 5, 0.25f)).addColorStop(1f, rgba(4, 4, 5, 0f)))
            g.beginPath(); g.ellipse(hp.x, hp.y, rad * (1f + st * 0.4f), rad * (1f - st * 0.2f), s.hd); g.fill()
        }
        val ea = lookAngle(s, s.x, s.y, s.hd)
        val bright = clampF(0.55f + s.alert * 0.45f - s.sleepy * 0.45f, 0.05f, 1f) * s.blink
        g.save()
        g.glow(rgba(242, 196, 109, 0.8f), 6f + s.alert * 10f)
        g.fs(rgba(242, 196, 109, bright))
        val fx = s.x + cos(ea) * 12f
        val fy = s.y + sin(ea) * 12f
        val nx = -sin(ea)
        val ny = cos(ea)
        for (sd in intArrayOf(-1, 1)) {
            g.beginPath(); g.ellipse(fx + nx * 7f * sd, fy + ny * 7f * sd, 3.2f, 1.6f + 1.2f * (1f - s.sleepy), ea + sd * 0.25f); g.fill()
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.fs(g.radial(cx, cy, 0f, cx, cy, 210f).addColorStop(0f, rgba(4, 4, 5, 0.85f)).addColorStop(0.6f, rgba(4, 4, 5, 0.4f)).addColorStop(1f, rgba(4, 4, 5, 0f)))
        g.dot(cx, cy, 210f)
        g.save(); g.glow(rgba(242, 196, 109, 0.8f), 20f)
        g.fs(rgba(242, 196, 109, 0.95f))
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(cx + sd * 52f + f.lx(), cy - 28f, 24f, 9f * f.blink, sd * -0.18f); g.fill() }
        g.ss(rgba(242, 196, 109, 0.85f)); g.lineWidth = 2.5f; g.roundCap = true
        val m = f.mouth
        g.beginPath(); g.moveTo(cx - 40f, cy + 50f); g.quadTo(cx, cy + 56f + m * 22f, cx + 40f, cy + 50f); g.quadTo(cx, cy + 50f - m * 4f, cx - 40f, cy + 50f); g.stroke()
        g.restore()
    }
}

class ContourArt : FormArt {
    private val line = intArrayOf(150, 226, 190)
    private fun lc(a: Float) = rgba(line[0], line[1], line[2], a)

    private fun ring(g: Ctx, cx: Float, cy: Float, r: Float, k: Int, hd: Float, stretch: Float, amp: Float, t: Float) {
        g.beginPath()
        for (i in 0..56) {
            val a = i / 56f * TAU
            val rr = r * (1f + stretch * cos(a - hd)) + sin(a * 3f + t * 1.7f + k) * amp + sin(a * 5f - t * 2.3f + k * 2f) * amp * 0.5f
            val x = cx + cos(a) * rr
            val y = cy + sin(a) * rr
            if (i == 0) g.moveTo(x, y) else g.lineTo(x, y)
        }
        g.stroke()
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x0D1311)); g.fillRect(0f, 0f, w, h)
        g.lineWidth = 1f; g.ss(lc(0.10f))
        var y = 40f
        while (y < h) {
            g.beginPath()
            var x = -10f
            while (x <= w + 10f) {
                val dx = x - s.x
                val dy = y - s.y
                val wt = exp(-(dx * dx + dy * dy) / (2f * 90f * 90f))
                val yy = y + sin(x * 0.018f + y * 0.01f + s.t * 0.15f) * 6f - dy * wt * 0.55f
                if (x == -10f) g.moveTo(x, yy) else g.lineTo(x, yy)
                x += 10f
            }
            g.stroke()
            y += 46f
        }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val st = min(1f, s.speed / 120f) * 0.28f
        val sc = 1f - s.sleepy * 0.3f
        for (k in 0 until 7) {
            g.ss(lc(0.95f - k * 0.11f))
            g.lineWidth = if (k == 0) 1.6f else 1.1f
            ring(g, s.x, s.y, (6f + k * 7.5f) * sc, k, s.hd, st, (0.4f + k * 0.7f) * (1f + s.alert * 1.5f) * (1f - s.sleepy * 0.6f), s.t * (1f - s.sleepy * 0.7f))
        }
        val ea = lookAngle(s, s.x, s.y, s.hd)
        g.fs(lc(s.blink * (if (s.sleepy > 0.6f) 0.3f else 1f)))
        val nx = -sin(ea)
        val ny = cos(ea)
        for (sd in intArrayOf(-1, 1)) g.dot(s.x + cos(ea) * 5f + nx * 4.5f * sd, s.y + sin(ea) * 5f + ny * 4.5f * sd, 1.7f)
        if (s.pokeT > 0f) {
            g.ss(lc(s.pokeT * 0.8f)); g.lineWidth = 1f
            g.beginPath(); g.arc(s.x, s.y, 60f + (1f - s.pokeT) * 60f); g.stroke()
        }
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        for (k in 0 until 7) { g.ss(lc(0.95f - k * 0.11f)); g.lineWidth = if (k == 0) 1.6f else 1.1f; ring(g, cx, cy, (6f + k * 7.5f) * 2.9f, k, 0f, 0f, (0.4f + k * 0.7f) * 0.4f, f.t) }
        for (sd in intArrayOf(-1, 1)) for (k in 0 until 3) {
            g.ss(lc(0.95f - k * 0.25f)); g.lineWidth = 1.1f
            g.beginPath(); g.ellipse(cx + sd * 48f + f.lx(), cy - 30f, 5f + k * 6f, (5f + k * 6f) * (0.15f + 0.85f * f.blink)); g.stroke()
        }
        g.ss(lc(0.95f)); g.lineWidth = 1.6f; g.beginPath()
        for (i in 0..60) { val u = i / 60f; val x = cx - 64f + u * 128f; val env = sin(PIF * u); g.lineTo(x, cy + 52f + sin(u * 38f + f.t * 18f) * f.mouth * 16f * env + sin(u * 13f - f.t * 7f) * 2f * env) }
        g.stroke()
    }
}

