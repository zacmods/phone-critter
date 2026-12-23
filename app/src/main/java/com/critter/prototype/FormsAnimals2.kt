package com.critter.prototype

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

// The third row of the canvas: O Owl, P Manta ray, Q Octopus, R Chameleon, S Hummingbird, T Wolf,
// U Phoenix, V Stone golem.

private val SIDES2 = intArrayOf(-1, 1)

class OwlArt : FormArt {
    private var flapP = 0f
    private var turn = 0f
    private val bodyC = rgb(0x857967)
    private val disc = rgb(0xCDC2B0)
    private val bar = rgba(60, 50, 40, 0.35f)
    private val eye = rgb(0xE7A83A)

    private fun owlFace(g: Ctx, r: Float, turn: Float, open: Float, blinkL: Float, blinkR: Float, beakOpen: Float, lookX: Float, lookY: Float) {
        g.fs(disc); g.beginPath(); g.ellipse(turn * r * 0.25f, 0f, r * (1f - abs(turn) * 0.25f), r * 0.85f); g.fill()
        g.ss(rgba(90, 75, 60, 0.4f)); g.lineWidth = max(1f, r * 0.03f)
        g.beginPath(); g.moveTo(turn * r * 0.25f, -r * 0.75f); g.lineTo(turn * r * 0.25f, -r * 0.1f); g.stroke()
        for (sd in SIDES2) {
            val ex = turn * r * 0.3f + sd * r * 0.42f * (1f - abs(turn) * 0.3f)
            val ey = -r * 0.05f
            val er = r * 0.3f * (if (sd.toFloat() == sign(turn)) 1f else 1f - abs(turn) * 0.25f)
            val b = clampF(open * (if (sd < 0) blinkL else blinkR), 0f, 1f)
            g.fs(rgb(0x2A231C)); g.dot(ex, ey, er * 1.12f)
            g.fs(eye); g.beginPath(); g.ellipse(ex, ey, er, er * b); g.fill()
            if (b > 0.25f) {
                g.fs(rgb(0x0E0B08)); g.dot(ex + lookX * er * 0.25f, ey + lookY * er * 0.2f, er * 0.52f)
                g.fs(rgba(255, 250, 235, 0.8f)); g.dot(ex - er * 0.25f, ey - er * 0.3f, er * 0.13f)
            }
            g.fs(bodyC); g.beginPath(); g.ellipse(ex, ey - er * (0.2f + (1f - b) * 0.9f), er * 1.15f, er * (1f - b) * 0.95f + 0.01f, 0f, PIF, TAU); g.fill()
        }
        val bx = turn * r * 0.35f
        g.fs(rgb(0x5A4A36)); g.beginPath(); g.moveTo(bx - r * 0.09f, r * 0.18f); g.lineTo(bx + r * 0.09f, r * 0.18f); g.lineTo(bx, r * 0.38f - beakOpen * r * 0.05f); g.closePath(); g.fill()
        if (beakOpen > 0.05f) {
            g.fs(rgb(0x3B2E20)); g.beginPath(); g.moveTo(bx - r * 0.06f, r * 0.26f + beakOpen * r * 0.05f); g.lineTo(bx + r * 0.06f, r * 0.26f + beakOpen * r * 0.05f); g.lineTo(bx, r * 0.36f + beakOpen * r * 0.2f); g.closePath(); g.fill()
        }
    }

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.linear(0f, 0f, 0f, h).addColorStop(0f, rgb(0x1B2028)).addColorStop(1f, rgb(0x101318))); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(230, 235, 255, 0.6f))
        for (i in 0 until 24) g.fillRect((i * 131.7f) % w, (i * 71.3f) % 600f + 160f, 1f, 1f)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val flying = s.speed > 60f
        flapP += dt * (if (flying) 9f else 0f)
        val look = s.look
        val want = if (look != null) clampF((look.x - s.x) / 120f, -1f, 1f) else if (abs(s.vx) > 10f) clampF(s.vx / 90f, -0.8f, 0.8f) else 0f
        turn = lerpF(turn, want, clampF(dt * 7f, 0f, 1f))
        val wink = s.sleepy > 0.6f && sin(s.t * 0.4f) > 0.92f
        var lx = 0f
        var ly = 0f
        if (look != null) { val a = atan2(look.y - s.y, look.x - s.x); lx = cos(a); ly = sin(a) }
        g.save(); g.translate(s.x, s.y + sin(s.t * 2f) * (if (flying) 3f else 0.8f))
        val r = 22f
        if (flying) {
            val fl = sin(flapP)
            g.fs(rgb(0x6E6354))
            for (sd in SIDES2) {
                g.beginPath(); g.moveTo(sd * 10f, -4f); g.quadTo(sd * 40f, -10f - fl * 26f, sd * 64f, -2f - fl * 34f); g.quadTo(sd * 44f, 10f - fl * 8f, sd * 12f, 14f); g.closePath(); g.fill()
                g.ss(bar); g.lineWidth = 1f
                for (k in 1 until 4) { g.beginPath(); g.moveTo(sd * (14f + k * 10f), 8f - fl * k * 3f); g.lineTo(sd * (20f + k * 11f), -4f - fl * (6f + k * 7f)); g.stroke() }
            }
        }
        g.fs(bodyC); g.beginPath(); g.ellipse(0f, 10f, r * 0.95f, r * 1.25f); g.fill()
        g.ss(bar); g.lineWidth = 1f
        for (k in 0 until 4) { g.beginPath(); g.moveTo(-10f + k * 1.5f, 14f + k * 6f); g.quadTo(0f, 17f + k * 6f, 10f - k * 1.5f, 14f + k * 6f); g.stroke() }
        g.fs(bodyC); g.beginPath(); g.ellipse(0f, -14f, r * 0.95f, r * 0.8f); g.fill()
        for (sd in SIDES2) { g.beginPath(); g.moveTo(sd * 12f + turn * 5f, -26f); g.lineTo(sd * 18f + turn * 5f, -38f); g.lineTo(sd * 5f + turn * 5f, -28f); g.closePath(); g.fill() }
        g.translate(0f, -12f)
        val open = 1f - s.sleepy * 0.85f
        owlFace(g, r * 0.8f, turn, open, if (wink) 1f / max(open, 0.2f) * s.blink else s.blink, s.blink, if (s.pokeT > 0.4f) 0.6f else 0f, lx, ly)
        if (!flying) {
            g.ss(rgb(0x4A3F33)); g.lineWidth = 2f
            for (sd in SIDES2) { g.beginPath(); g.moveTo(sd * 6f, 40f); g.lineTo(sd * 6f, 46f); g.moveTo(sd * 6f, 46f); g.lineTo(sd * 9f, 49f); g.moveTo(sd * 6f, 46f); g.lineTo(sd * 3f, 49f); g.stroke() }
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.fs(bodyC); g.beginPath(); g.ellipse(0f, 0f, 150f, 140f); g.fill()
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(sd * 80f, -110f); g.lineTo(sd * 120f, -170f); g.lineTo(sd * 40f, -120f); g.closePath(); g.fill() }
        val look = f.look
        var lx = 0f; var ly = 0f
        if (look != null) { val a = atan2(look.y - FACE_CY, look.x - FACE_CX); lx = cos(a); ly = sin(a) }
        owlFace(g, 118f, lx * 0.15f, 1f, f.blink, f.blink, f.mouth, lx, ly)
        g.restore()
    }
}

class MantaArt : FormArt {
    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x062230)); g.fillRect(0f, 0f, w, h)
        g.ss(rgba(160, 220, 235, 0.05f)); g.lineWidth = 2f
        var i = 0
        while (i * 100f < h) {
            g.beginPath()
            var x = 0f
            while (x <= w) { g.lineTo(x, i * 100f + 40f + sin(x * 0.03f + s.t * 0.8f + i) * 14f + sin(x * 0.07f - s.t * 0.5f) * 6f); x += 15f }
            g.stroke(); i++
        }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val flap = sin(s.t * (if (s.sleepy > 0.5f) 0.8f else 1.8f + s.speed * 0.012f))
        g.fs(rgba(0, 0, 0, 0.25f)); g.beginPath(); g.ellipse(s.x + 14f, s.y + 22f, 40f, 26f, s.hd); g.fill()
        g.save(); g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        val span = 52f * (1f - s.sleepy * 0.1f)
        val tipY = 6f + flap * 10f
        val dark = rgb(0x132E3A)
        g.fs(dark)
        g.beginPath(); g.moveTo(0f, -24f)
        g.quadTo(span * 0.5f, -22f, span, tipY - 4f); g.quadTo(span * 0.65f, tipY + 10f, 10f, 22f)
        g.lineTo(-10f, 22f); g.quadTo(-span * 0.65f, tipY + 10f, -span, tipY - 4f); g.quadTo(-span * 0.5f, -22f, 0f, -24f); g.fill()
        g.fs(rgba(214, 228, 230, 0.75f))
        for (sd in SIDES2) { g.beginPath(); g.moveTo(sd * 6f, -14f); g.quadTo(sd * 22f, -12f, sd * 30f, -2f + flap * 4f); g.quadTo(sd * 18f, -4f, sd * 8f, -6f); g.closePath(); g.fill() }
        g.fs(dark)
        for (sd in SIDES2) { g.beginPath(); g.ellipse(sd * 8f, -27f, 3f, 7f, sd * 0.3f); g.fill() }
        g.ss(dark); g.lineWidth = 1.5f
        g.beginPath(); g.moveTo(0f, 22f); g.quadTo(sin(s.t * 2f) * 6f, 40f, sin(s.t * 2f - 1f) * 4f, 56f); g.stroke()
        g.fs(rgba(214, 228, 230, 0.9f))
        for (sd in SIDES2) g.dot(sd * 13f, -18f, if (s.blink < 0.5f) 0.5f else 1.4f)
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY + 10f)
        val fl = sin(f.t * 1.2f) * 8f
        g.fs(rgb(0xDCE6E8))
        g.beginPath(); g.moveTo(-170f, -10f + fl); g.quadTo(-100f, -90f, 0f, -80f); g.quadTo(100f, -90f, 170f, -10f + fl); g.quadTo(100f, 70f, 0f, 90f); g.quadTo(-100f, 70f, -170f, -10f + fl); g.fill()
        g.ss(rgba(20, 46, 58, 0.35f)); g.lineWidth = 2f
        for (sd in intArrayOf(-1, 1)) for (k in 0 until 5) { g.beginPath(); g.moveTo(sd * (40f + k * 12f), 30f + k * 4f); g.quadTo(sd * (46f + k * 12f), 46f + k * 4f, sd * (40f + k * 12f), 60f + k * 2f); g.stroke() }
        g.fs(rgb(0x132E3A))
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(sd * 30f, -78f); g.quadTo(sd * 60f, -130f - f.mouth * 10f, sd * 26f, -150f); g.quadTo(sd * 44f, -120f, sd * 16f, -82f); g.closePath(); g.fill() }
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.ellipse(sd * 72f + f.lx(div = 60f, lim = 3f), -40f, 7f, 7f * f.blink); g.fill() }
        g.fs(rgb(0x0B1F28)); val mh = 6f + f.mouth * 34f
        g.beginPath(); g.roundRect(-33f, -14f - mh / 2f, 66f, mh, 8f); g.fill()
        g.restore()
    }
}

class OctopusArt : FormArt {
    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x10191B)); g.fillRect(0f, 0f, w, h)
        g.fs(rgba(200, 190, 170, 0.04f))
        for (i in 0 until 70) g.dot((i * 53.1f) % w, (i * 97.7f) % h, 2f + (i % 4))
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val moving = min(1f, s.speed / 50f)
        val flush = clampF(s.alert + (if (s.pose == RoamPose.Sniff) 0.4f else 0f), 0f, 1f)
        val hide = s.sleepy
        fun col(a: Float) = rgba(
            lerpF(lerpF(178f, 214f, flush), 38f, hide * 0.75f).toInt(),
            lerpF(lerpF(104f, 72f, flush), 52f, hide * 0.75f).toInt(),
            lerpF(lerpF(84f, 58f, flush), 54f, hide * 0.75f).toInt(), a,
        )
        g.save(); g.translate(s.x, s.y)
        g.roundCap = true
        for (j in 0 until 8) {
            val spreadA = s.hd + PIF + (j - 3.5f) * lerpF(0.75f, 0.16f, moving)
            g.ss(col(0.95f))
            var px = 0f
            var py = 0f
            var a = spreadA
            val segs = 12
            val len = lerpF(5f, 6.5f, moving)
            val xs = FloatArray(segs + 1)
            val ys = FloatArray(segs + 1)
            for (k in 1..segs) {
                a += sin(s.t * 2.2f + j * 1.3f + k * 0.5f) * 0.18f * (1f - moving * 0.5f) + (if (k > segs - 4) (if (j % 2 == 1) 0.35f else -0.35f) * (1f - moving) else 0f)
                px += cos(a) * len; py += sin(a) * len
                xs[k] = px; ys[k] = py
            }
            for (k in 0 until segs) { g.lineWidth = 7f * (1f - k.toFloat() / segs) + 0.8f; g.beginPath(); g.moveTo(xs[k], ys[k]); g.lineTo(xs[k + 1], ys[k + 1]); g.stroke() }
            g.fs(rgba(240, 215, 195, 0.5f * (1f - hide * 0.8f)))
            var k = 2
            while (k < segs - 2) { g.dot(xs[k], ys[k], 1.1f); k += 2 }
        }
        g.roundCap = false
        g.rotate(s.hd + PIF / 2f)
        val pulse = 1f + sin(s.t * 2.5f) * 0.04f
        g.fs(col(1f)); g.beginPath(); g.ellipse(0f, -10f, 14f * pulse, 20f / pulse); g.fill()
        g.fs(rgba(255, 230, 210, 0.12f)); g.beginPath(); g.ellipse(-4f, -18f, 4f, 7f, -0.3f); g.fill()
        val look = s.look
        val la = if (look != null) clampF(wrapAngle(atan2(look.y - s.y, look.x - s.x) - s.hd), -0.6f, 0.6f) else 0f
        for (sd in SIDES2) {
            g.fs(rgb(0xE8D9B8)); g.dot(sd * 10f, 2f, 4.2f)
            g.fs(rgb(0x121416)); g.beginPath(); g.ellipse(sd * 10f + la * 1.5f, 2f, 2.8f, if (s.blink < 0.5f || hide > 0.6f) 0.4f else 1.1f); g.fill()
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val col = rgb(0xB26854)
        g.save(); g.translate(FACE_CX, FACE_CY - 10f)
        g.ss(fade(col, 0.9f)); g.roundCap = true
        for (j in 0 until 8) {
            var a = PIF * 0.12f + j / 7f * PIF * 0.76f; var x = cos(a) * 70f; var y = 60f + sin(a) * 30f
            for (k in 0 until 12) {
                val na = a + sin(f.t * 1.5f + j + k * 0.4f) * 0.12f + (if (k > 7) (if (j < 4) 0.4f else -0.4f) else 0f)
                val nx = x + cos(na) * 14f; val ny = y + sin(na) * 14f
                g.lineWidth = 18f * (1f - k / 12f) + 2f; g.beginPath(); g.moveTo(x, y); g.lineTo(nx, ny); g.stroke()
                x = nx; y = ny; a = na
            }
        }
        g.roundCap = false
        g.fs(col); g.beginPath(); g.ellipse(0f, -40f, 110f, 130f); g.fill()
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) { g.fs(rgb(0xE8D9B8)); g.dot(sd * 48f, 20f, 22f); g.fs(rgb(0x121416)); g.beginPath(); g.ellipse(sd * 48f + lx, 20f, 15f, 5.5f * f.blink); g.fill() }
        g.fs(rgba(60, 24, 20, 0.85f)); g.beginPath(); g.ellipse(0f, 70f, 9f + f.mouth * 4f, 3f + f.mouth * 11f); g.fill()
        g.restore()
    }
}

class ChameleonArt(private val r: Random) : FormArt {
    private var dist = 0f
    private var eyeL = 0f
    private var eyeR = 0f
    private var eyeRTarget = 0f
    private var eyeRT = 0f
    private var tongue = 0f
    private var mood = 0f
    private val face = Facing()

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0xE2E0D8)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val moving = s.speed > 6f
        dist += s.speed * dt
        mood = lerpF(mood, clampF(s.alert + (if (s.pose == RoamPose.Sniff) 0.5f else 0f), 0f, 1f), clampF(dt * 2f, 0f, 1f))
        val base = rgba(lerpF(96f, 64f, mood).toInt(), lerpF(130f, 150f, mood).toInt(), lerpF(86f, 150f, mood).toInt())
        val band = rgba(lerpF(70f, 220f, mood).toInt(), lerpF(100f, 120f, mood).toInt(), lerpF(60f, 50f, mood).toInt(), 0.85f)
        eyeRT -= dt
        if (eyeRT <= 0f) { eyeRTarget = (r.nextFloat() - 0.5f) * 2.4f; eyeRT = 0.6f + r.nextFloat() * 1.6f }
        val look = s.look
        val lookA = if (look != null) atan2(look.y - s.y, (look.x - s.x) * f) else eyeRTarget * 0.6f
        eyeL = lerpF(eyeL, lookA, clampF(dt * 6f, 0f, 1f))
        eyeR = lerpF(eyeR, eyeRTarget, clampF(dt * 4f, 0f, 1f))
        if (s.pokeT > 0.95f) tongue = 1f
        tongue = max(0f, tongue - dt * 2.2f)
        val rock = if (moving) sin(dist * 0.12f) * 0.05f else sin(s.t * 0.9f) * 0.015f
        g.save(); g.translate(s.x, s.y); g.scale(f * 1.1f, 1.1f); g.rotate(rock)
        g.ss(base); g.roundCap = true
        var tx = -22f
        var ty = 2f
        var ta = PIF * 0.95f
        g.beginPath(); g.moveTo(tx, ty)
        for (k in 0 until 14) { ta += 0.32f + s.sleepy * 0.1f; tx += cos(ta) * (4.4f - k * 0.22f); ty += sin(ta) * (4.4f - k * 0.22f); g.lineTo(tx, ty) }
        g.lineWidth = 3.4f; g.stroke()
        g.lineWidth = 3f
        for ((x, ph) in listOf(-12f to 0f, -8f to PIF, 9f to PIF, 13f to 0f)) {
            val sw = if (moving) sin(dist * 0.12f + ph) * 5f else 0f
            g.beginPath(); g.moveTo(x, 6f); g.lineTo(x + sw * 0.5f + 3f, 13f); g.lineTo(x + sw, 19f); g.stroke()
        }
        g.roundCap = false
        g.fs(base); g.beginPath(); g.moveTo(-24f, 4f); g.quadTo(-20f, -16f, 4f, -14f); g.quadTo(14f, -13f, 18f, -6f); g.quadTo(16f, 8f, -2f, 9f); g.quadTo(-18f, 10f, -24f, 4f); g.fill()
        g.fs(band)
        for (k in 0 until 4) { g.beginPath(); g.ellipse(-14f + k * 8f, -2f, 2.4f, 6f, 0.2f); g.fill() }
        g.ss(band); g.lineWidth = 1.2f
        g.beginPath(); g.moveTo(-20f, -10f); for (k in 0 until 8) g.lineTo(-18f + k * 4f, -14f - (k % 2) * 2f); g.stroke()
        g.fs(base); g.beginPath(); g.moveTo(12f, -12f); g.lineTo(20f, -20f); g.lineTo(32f, -4f); g.quadTo(28f, 4f, 16f, 4f); g.closePath(); g.fill()
        if (tongue > 0f) {
            val reach = sin(tongue * PIF) * 44f
            g.ss(rgb(0xC8607A)); g.lineWidth = 2f; g.beginPath(); g.moveTo(31f, -2f); g.lineTo(31f + reach, -2f); g.stroke()
            g.fs(rgb(0xC8607A)); g.dot(31f + reach, -2f, 3f)
        }
        g.fs(base); g.dot(22f, -9f, 6f)
        g.fs(rgb(0x16140F))
        if (s.blink > 0.5f && s.sleepy < 0.6f) g.dot(22f + cos(eyeL) * 2.6f, -9f + sin(eyeL) * 2.6f, 1.8f) else g.fillRect(19f, -9.5f, 6f, 1f)
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val base = rgba(96, 130, 86)
        val band = rgba(70, 100, 60, 0.85f)
        val look = f.look
        val left = if (look != null) atan2(look.y - FACE_CY, look.x - FACE_CX) else sin(f.t * 0.7f) * 0.8f
        val right = sin(f.t * 0.53f + 2f) * 1.2f
        g.save(); g.translate(FACE_CX, FACE_CY)
        g.fs(base)
        g.beginPath(); g.moveTo(0f, -170f); g.quadTo(110f, -120f, 120f, 10f); g.quadTo(110f, 110f, 0f, 130f); g.quadTo(-110f, 110f, -120f, 10f); g.quadTo(-110f, -120f, 0f, -170f); g.fill()
        g.ss(band); g.lineWidth = 3f
        for (k in 0 until 5) { g.beginPath(); g.moveTo(-70f + k * 35f, -100f + kotlin.math.abs(k - 2) * 18f); g.lineTo(-60f + k * 30f, -40f); g.stroke() }
        for ((sd, a) in listOf(-1 to left, 1 to right)) {
            g.fs(base); g.dot(sd * 78f, 0f, 44f)
            g.ss(fade(band, 0.8f)); g.lineWidth = 2f
            for (r in floatArrayOf(30f, 38f)) { g.beginPath(); g.arc(sd * 78f, 0f, r); g.stroke() }
            g.fs(rgb(0x16140F)); g.beginPath(); g.ellipse(sd * 78f + cos(a + (if (sd > 0) 0f else PIF)) * 14f, sin(a) * 14f, 9f, 9f * f.blink); g.fill()
        }
        g.ss(rgb(0x2E2A20)); g.lineWidth = 3f; g.roundCap = true
        g.beginPath(); g.moveTo(-70f, 70f); g.quadTo(0f, 96f + f.mouth * 22f, 70f, 70f); g.stroke(); g.roundCap = false
        if (f.mouth > 0.2f) { g.fs(rgba(200, 96, 122, 0.8f)); g.beginPath(); g.ellipse(0f, 86f + f.mouth * 8f, 14f, 4f + f.mouth * 5f); g.fill() }
        g.restore()
    }
}

class HummingbirdArt : FormArt {
    private var tilt = 0f
    private val face = Facing()

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0x121419)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val perched = s.sleepy > 0.5f
        tilt = lerpF(tilt, clampF(s.vx * f / 260f, -0.15f, 0.55f) + (if (s.pose == RoamPose.Sniff) 0.5f else 0f), clampF(dt * 8f, 0f, 1f))
        val sip = if (s.pose == RoamPose.Sniff) sin(s.t * 10f) * 2f else 0f
        g.save(); g.translate(s.x + sip * f, s.y + sin(s.t * 4f) * (if (perched) 0f else 1.5f)); g.scale(f * 1.15f, 1.15f); g.rotate(tilt)
        if (!perched) {
            g.fs(rgba(190, 210, 220, 0.16f))
            for (sd in SIDES2) { g.beginPath(); g.moveTo(-2f, -4f); g.quadTo(-6f, -4f + sd * 30f, -22f, -2f + sd * 28f); g.quadTo(-12f, -4f + sd * 10f, -2f, -4f); g.fill() }
            val wv = sin(s.t * 70f)
            g.ss(rgba(200, 220, 230, 0.35f)); g.lineWidth = 1f; g.beginPath(); g.moveTo(-2f, -4f); g.lineTo(-18f, -4f + wv * 26f); g.stroke()
        }
        g.fs(rgb(0x2E5E4E)); g.beginPath(); g.moveTo(-14f, 2f); g.lineTo(-26f, 6f + if (perched) 6f else 0f); g.lineTo(-24f, 10f + if (perched) 6f else 0f); g.lineTo(-12f, 5f); g.closePath(); g.fill()
        g.fs(g.linear(-10f, -8f, 8f, 8f).addColorStop(0f, rgb(0x3E8F6E)).addColorStop(1f, rgb(0x1F4A3D)))
        g.beginPath(); g.ellipse(-3f, 0f, 12f, 6.5f, -0.15f); g.fill()
        if (perched) {
            g.fs(rgb(0x1F4A3D)); g.beginPath(); g.ellipse(-5f, -1f, 10f, 4f, -0.1f); g.fill()
            g.ss(rgb(0x555555)); g.lineWidth = 1f; g.beginPath(); g.moveTo(-4f, 6f); g.lineTo(-4f, 10f); g.stroke()
        }
        val sheen = 0.5f + 0.5f * sin(s.t * 2f + s.x * 0.03f)
        g.fs(rgba((170 + sheen * 70).toInt(), 30, (90 + sheen * 60).toInt()))
        g.beginPath(); g.ellipse(6f, 2f, 4.5f, 3.6f, 0.3f); g.fill()
        g.fs(rgb(0x2A5A4A)); g.dot(8f, -3f, 5f)
        g.ss(rgb(0x1A1A1A)); g.lineWidth = 1.4f; g.beginPath(); g.moveTo(12f, -3f); g.lineTo(28f, -1f); g.stroke()
        val awake = s.blink > 0.5f && !perched
        g.fs(if (awake) rgb(0x0A0A0A) else rgb(0x1F4A3D)); g.dot(9f, -4f, 1.4f)
        if (awake) { g.fs(rgba(255, 255, 255, 0.7f)); g.fillRect(9.2f, -5f, 0.8f, 0.8f) }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY - 10f)
        val sheen = 0.5f + 0.5f * sin(f.t * 1.5f)
        g.fs(rgba((170 + sheen * 70).toInt(), 30, (90 + sheen * 60).toInt()))
        g.beginPath(); g.moveTo(-110f, 40f); g.quadTo(0f, 200f, 110f, 40f); g.quadTo(0f, 90f, -110f, 40f); g.fill()
        g.fs(g.radial(-30f, -40f, 10f, 0f, 0f, 130f).addColorStop(0f, rgb(0x4FA582)).addColorStop(1f, rgb(0x1F4A3D)))
        g.dot(0f, -10f, 112f)
        val lx = f.lx(div = 60f, lim = 3f); val ly = f.ly(lim = 3f)
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0x0A0A0A)); g.beginPath(); g.ellipse(sd * 52f + lx, -30f + ly, 15f, 15f * f.blink); g.fill()
            g.fs(rgba(255, 255, 255, 0.75f)); g.dot(sd * 52f + lx - 5f, -36f + ly, 3f * f.blink)
        }
        val m = f.mouth; g.fs(rgb(0x1A1A1A))
        g.beginPath(); g.moveTo(-7f, 18f); g.lineTo(7f, 18f); g.lineTo(1.5f + m * 6f, 150f); g.lineTo(-1.5f, 150f); g.closePath(); g.fill()
        g.beginPath(); g.moveTo(-6f, 26f); g.lineTo(-1f, 26f); g.lineTo(-3f - m * 12f, 146f); g.lineTo(-5f - m * 12f, 146f); g.closePath(); g.fill()
        g.restore()
    }
}

class WolfArt : FormArt {
    private var dist = 0f
    private var ears = 0f
    private val face = Facing()
    private val g1 = rgb(0x9DA5AF)
    private val g2 = rgb(0x5E6773)
    private val g3 = rgb(0xD7DBDF)
    private val dark = rgb(0x2A2F37)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(g.linear(0f, 0f, 0f, h).addColorStop(0f, rgb(0x171C25)).addColorStop(1f, rgb(0x0E1117))); g.fillRect(0f, 0f, w, h)
        g.fs(g.radial(300f, 210f, 0f, 300f, 210f, 90f).addColorStop(0f, rgba(230, 234, 240, 0.10f)).addColorStop(1f, rgba(230, 234, 240, 0f))); g.dot(300f, 210f, 90f)
        g.fs(rgba(232, 236, 242, 0.85f)); g.dot(300f, 210f, 16f)
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val f = face.of(s)
        val moving = s.speed > 8f
        val run = s.speed > 90f
        dist += s.speed * dt
        ears = lerpF(ears, if (s.alert > 0.2f || s.look != null) 1f else 0f, clampF(dt * 6f, 0f, 1f))
        g.save(); g.translate(s.x, s.y); g.scale(f * 1.15f, 1.15f)
        val curl = s.sleepy
        val ph = dist * (if (run) 0.11f else 0.15f)
        val bob = if (moving) sin(ph * 2f) * 1.5f else 0f
        if (curl > 0.5f) {
            g.fs(g2); g.beginPath(); g.ellipse(0f, 6f, 26f, 13f); g.fill()
            g.fs(g1); g.beginPath(); g.ellipse(4f, 3f, 20f, 9f); g.fill()
            g.fs(g3); g.beginPath(); g.moveTo(-26f, 8f); g.quadTo(-10f, 20f, 14f, 14f); g.quadTo(-6f, 12f, -26f, 8f); g.fill()
            g.fs(g1); g.beginPath(); g.ellipse(18f, 6f, 9f, 7f); g.fill(); g.beginPath(); g.moveTo(22f, 2f); g.lineTo(30f, 8f); g.lineTo(22f, 10f); g.fill()
            g.fs(dark); g.fillRect(17f, 5f, 4f, 0.9f)
        } else {
            g.ss(g2); g.lineWidth = 3.4f; g.roundCap = true
            for ((x, o) in listOf(-14f to 0f, -10f to PIF * (if (run) 0.15f else 1f), 12f to PIF, 16f to (if (run) PIF * 1.15f else 0f))) {
                val sw = if (moving) sin(ph + o) * (if (run) 9f else 6f) else 0f
                g.beginPath(); g.moveTo(x, 4f + bob); g.lineTo(x + sw * 0.6f, 13f); g.lineTo(x + sw, 22f); g.stroke()
            }
            g.roundCap = false
            val wag = sin(s.t * (if (s.alert > 0.3f) 8f else 2f)) * 0.15f
            g.fs(g2); g.beginPath(); g.moveTo(-20f, -4f + bob); g.quadTo(-36f, -2f + wag * 20f, -40f, 10f + wag * 10f); g.quadTo(-30f, 6f, -20f, 3f + bob); g.fill()
            g.fs(g1); g.beginPath(); g.moveTo(-22f, -3f + bob); g.quadTo(-18f, -12f + bob, 6f, -12f + bob); g.quadTo(18f, -12f + bob, 22f, -2f + bob); g.quadTo(18f, 8f + bob, 4f, 7f + bob); g.lineTo(-18f, 6f + bob); g.closePath(); g.fill()
            g.fs(g2); g.beginPath(); g.moveTo(-18f, -9f + bob); g.quadTo(0f, -15f + bob, 16f, -10f + bob); g.lineTo(10f, -6f + bob); g.quadTo(-4f, -9f + bob, -18f, -4f + bob); g.closePath(); g.fill()
            val look = s.look
            val ha = if (look != null) clampF(atan2(look.y - s.y, (look.x - s.x) * f) * 0.4f, -0.35f, 0.35f) else if (moving) 0.15f else -0.05f
            g.save(); g.translate(20f, -8f + bob); g.rotate(ha)
            g.fs(g3); g.beginPath(); g.moveTo(-6f, 4f); g.quadTo(4f, 12f, 10f, 4f); g.lineTo(0f, 0f); g.fill()
            g.fs(g1); g.beginPath(); g.moveTo(-6f, -6f); g.lineTo(4f, -8f); g.lineTo(18f, -2f); g.lineTo(19f, 2f); g.lineTo(8f, 5f); g.lineTo(-6f, 5f); g.closePath(); g.fill()
            g.fs(g2)
            g.beginPath(); g.moveTo(-4f, -6f); g.lineTo(-2f, -16f + (1f - ears) * 6f); g.lineTo(3f, -7f); g.closePath(); g.fill()
            g.beginPath(); g.moveTo(1f, -7f); g.lineTo(4f, -15f + (1f - ears) * 6f); g.lineTo(7f, -6f); g.closePath(); g.fill()
            g.fs(dark); g.dot(18.5f, 0f, 1.6f)
            g.fs(if (s.blink > 0.5f) rgb(0xE8C46A) else g2); g.beginPath(); g.ellipse(6f, -3f, 1.8f, 1f, -0.2f); g.fill()
            g.restore()
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        g.save(); g.translate(FACE_CX, FACE_CY)
        fun tri(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, c: Int) { g.fs(c); g.beginPath(); g.moveTo(ax, ay); g.lineTo(bx, by); g.lineTo(cx, cy); g.closePath(); g.fill() }
        for (sd in intArrayOf(-1, 1)) {
            tri(sd * 40f, -100f, sd * 110f, -190f, sd * 120f, -60f, g2); tri(sd * 60f, -105f, sd * 104f, -165f, sd * 108f, -80f, rgb(0x3B424C))
            tri(0f, -120f, sd * 120f, -60f, sd * 60f, 0f, g1); tri(sd * 120f, -60f, sd * 130f, 30f, sd * 60f, 0f, g2)
            tri(sd * 60f, 0f, sd * 130f, 30f, sd * 70f, 90f, g1); tri(0f, 40f, sd * 60f, 0f, sd * 70f, 90f, g3)
            tri(0f, -120f, sd * 60f, 0f, 0f, 40f, if (sd < 0) rgb(0xAAB2BB) else rgb(0x8F98A3))
        }
        val lx = f.lx(div = 60f, lim = 3f)
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0xE8C46A)); g.beginPath(); g.moveTo(sd * 30f + lx, -30f); g.lineTo(sd * 62f + lx, -42f * f.blink - 30f * (1f - f.blink)); g.lineTo(sd * 58f + lx, -22f); g.closePath(); g.fill()
            g.fs(dark); g.dot(sd * 48f + lx, -30f, 3.5f * f.blink)
        }
        tri(-20f, 40f, 20f, 40f, 0f, 62f, dark)
        val m = f.mouth
        g.fs(dark); g.beginPath(); g.moveTo(-34f, 82f); g.lineTo(0f, 74f); g.lineTo(34f, 82f); g.lineTo(0f, 88f + m * 30f); g.closePath(); g.fill()
        if (m > 0.15f) for (sd in intArrayOf(-1, 1)) tri(sd * 18f, 80f, sd * 13f, 80f, sd * 15f, 88f + m * 6f, g3)
        g.restore()
    }
}

class PhoenixArt(private val r: Random) : FormArt {
    private var flapP = 0f
    private class Spark(var x: Float, var y: Float, val vx: Float, val vy: Float, var a: Float)
    private val sparks = ArrayList<Spark>()
    private fun fire(k: Float, a: Float) = rgba(255, lerpF(214f, 70f, k).toInt(), lerpF(122f, 30f, k).toInt(), a)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) { g.fs(rgb(0x130A08)); g.fillRect(0f, 0f, w, h) }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val ember = s.sleepy
        flapP += dt * (if (ember > 0.5f) 0f else 5f + min(1f, s.speed / 80f) * 4f)
        val heat = 1f - ember * 0.75f
        g.save(); g.additive = true
        val n = 22
        val pts = spine(s, n, 7f)
        val nm = normals(pts)
        g.roundCap = true
        for (k in 0 until 3) {
            val off = (k - 1) * 6f
            for (i in 2 until n - 1) {
                val u = i.toFloat() / n
                val fl = sin(s.t * 9f + i * 0.8f + k * 2f) * 3f * u
                val a = pts[i]; val b = pts[i + 1]
                g.ss(fire(u, (0.5f - u * 0.4f) * heat)); g.lineWidth = (if (k == 1) 6f else 4f) * (1f - u) + 1f
                g.beginPath()
                g.moveTo(a.x + nm[i].x * (off * u * 2f + fl), a.y + nm[i].y * (off * u * 2f + fl))
                g.lineTo(b.x + nm[i + 1].x * (off * u * 2f + fl), b.y + nm[i + 1].y * (off * u * 2f + fl))
                g.stroke()
            }
        }
        g.roundCap = false
        if (r.nextFloat() < dt * 20f * heat) sparks += Spark(s.x + (r.nextFloat() - 0.5f) * 16f, s.y + (r.nextFloat() - 0.5f) * 16f, (r.nextFloat() - 0.5f) * 20f, -10f - r.nextFloat() * 30f, 0.9f)
        g.save(); g.translate(s.x, s.y); g.rotate(s.hd + PIF / 2f)
        val fl = sin(flapP)
        val span = 46f * (1f - ember * 0.8f)
        for (sd in SIDES2) {
            g.fs(fire(0.4f, 0.55f * heat))
            g.beginPath(); g.moveTo(sd * 4f, -4f); g.quadTo(sd * span * 0.6f, -18f - fl * 14f, sd * span, -6f - fl * 22f); g.quadTo(sd * span * 0.7f, 4f, sd * 6f, 8f); g.closePath(); g.fill()
            g.fs(fire(0.1f, 0.35f * heat))
            g.beginPath(); g.moveTo(sd * 4f, -2f); g.quadTo(sd * span * 0.45f, -10f - fl * 8f, sd * span * 0.7f, -4f - fl * 14f); g.quadTo(sd * span * 0.4f, 2f, sd * 5f, 5f); g.closePath(); g.fill()
        }
        g.fs(g.radial(0f, 0f, 0f, 0f, 0f, 14f).addColorStop(0f, fire(0f, 0.95f * max(heat, 0.5f))).addColorStop(1f, fire(0.9f, 0f)))
        g.beginPath(); g.ellipse(0f, 0f, 8f, 14f); g.fill()
        g.lineWidth = 1.4f
        for (k in -1..1) { g.ss(fire(0.3f, 0.6f * heat)); g.beginPath(); g.moveTo(k * 2f, -12f); g.quadTo(k * 6f, -22f + sin(s.t * 6f + k) * 2f, k * 4f, -28f); g.stroke() }
        if (s.blink > 0.5f && ember < 0.6f) { g.fs(rgba(255, 255, 240, 0.95f)); for (sd in SIDES2) g.dot(sd * 3f, -8f, 1.2f) }
        g.restore()
        val it = sparks.iterator()
        while (it.hasNext()) {
            val sp = it.next(); sp.x += sp.vx * dt; sp.y += sp.vy * dt; sp.a -= dt * 0.8f
            if (sp.a <= 0f) { it.remove(); continue }
            g.fs(fire(1f - sp.a, sp.a)); g.fillRect(sp.x, sp.y, 1.6f, 1.6f)
        }
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.save(); g.additive = true; g.roundCap = true
        for (k in 0 until 9) { val a = -PIF / 2f + (k - 4) * 0.22f; g.ss(fire(k / 9f, 0.45f)); g.lineWidth = 10f; g.beginPath(); g.moveTo(cx + cos(a) * 80f, cy - 40f + sin(a) * 80f); g.quadTo(cx + cos(a) * 150f + sin(f.t * 3f + k) * 10f, cy - 40f + sin(a) * 150f, cx + cos(a) * 210f, cy - 40f + sin(a) * 210f); g.stroke() }
        g.roundCap = false
        g.fs(g.radial(cx, cy - 10f, 10f, cx, cy, 140f).addColorStop(0f, fire(0.05f, 0.9f)).addColorStop(0.7f, fire(0.5f, 0.6f)).addColorStop(1f, fire(1f, 0f)))
        g.dot(cx, cy, 140f)
        g.additive = false
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) {
            g.fs(rgb(0x2A0E06)); g.beginPath(); g.ellipse(cx + sd * 44f + lx, cy - 24f, 12f, 9f * f.blink, sd * 0.25f); g.fill()
            g.fs(rgba(255, 250, 230, 0.95f)); g.dot(cx + sd * 44f + lx, cy - 24f, 3f * f.blink)
        }
        val m = f.mouth
        g.fs(rgb(0x3A1406)); g.beginPath(); g.moveTo(cx - 14f, cy + 20f); g.lineTo(cx + 14f, cy + 20f); g.lineTo(cx, cy + 50f - m * 6f); g.closePath(); g.fill()
        g.fs(rgb(0x5A200A)); g.beginPath(); g.moveTo(cx - 9f, cy + 30f + m * 6f); g.lineTo(cx + 9f, cy + 30f + m * 6f); g.lineTo(cx, cy + 52f + m * 20f); g.closePath(); g.fill()
        g.restore()
    }
}

class GolemArt(r: Random) : FormArt {
    private class Shard(val a: Float, val rad: Float, val xs: FloatArray, val ys: FloatArray, var rot: Float, val spin: Float, val ph: Float, val tone: Float) {
        var x = Float.NaN
        var y = 0f
    }
    private val shards = List(13) { i ->
        val sides = 4 + r.nextInt(3)
        val sz = if (i == 0) 14f else 6f + r.nextFloat() * 7f
        val xs = FloatArray(sides)
        val ys = FloatArray(sides)
        for (k in 0 until sides) {
            val aa = k.toFloat() / sides * TAU + r.nextFloat() * 0.5f
            xs[k] = cos(aa) * sz * (0.7f + r.nextFloat() * 0.5f)
            ys[k] = sin(aa) * sz * (0.7f + r.nextFloat() * 0.5f)
        }
        Shard(i / 13f * TAU + r.nextFloat() * 0.3f, if (i == 0) 0f else 12f + r.nextFloat() * 16f, xs, ys, r.nextFloat() * TAU, (r.nextFloat() - 0.5f) * 0.6f, r.nextFloat() * TAU, 0.8f + r.nextFloat() * 0.4f)
    }
    private fun core(a: Float) = rgba(130, 210, 255, a)

    override fun den(g: Ctx, s: Roamer, w: Float, h: Float) {
        g.fs(rgb(0x1C1C1A)); g.fillRect(0f, 0f, w, h)
        g.ss(rgba(255, 255, 255, 0.03f)); g.lineWidth = 1f
        for (i in 0 until 14) { g.beginPath(); g.moveTo(0f, 70f * i + 20f); g.lineTo(w, 70f * i + 50f); g.stroke() }
    }

    override fun body(g: Ctx, s: Roamer, dt: Float) {
        val spread = 1f + s.alert * 0.7f + (if (s.pokeT > 0f) 0.5f else 0f) - s.sleepy * 0.35f
        val glow = clampF(0.5f + s.alert * 0.5f - s.sleepy * 0.4f, 0.08f, 1f)
        g.fs(g.radial(s.x, s.y, 0f, s.x, s.y, 40f).addColorStop(0f, core(0.4f * glow)).addColorStop(1f, core(0f)))
        g.dot(s.x, s.y, 40f)
        for ((i, sh) in shards.withIndex()) {
            val orbit = sh.a + s.t * 0.15f * (1f - s.sleepy) + (if (s.pokeT > 0f) s.pokeT * 2f else 0f)
            var tx = s.x + cos(orbit) * sh.rad * spread + sin(s.t * 1.3f + sh.ph) * 2f
            var ty = s.y + sin(orbit) * sh.rad * spread * 0.9f + cos(s.t * 1.1f + sh.ph) * 2f
            if (i > 0) { val lag = 0.04f + (i % 4) * 0.03f; tx -= s.vx * lag; ty -= s.vy * lag }
            if (sh.x.isNaN()) { sh.x = tx; sh.y = ty }
            sh.x = lerpF(sh.x, tx, clampF(dt * 6f, 0f, 1f)); sh.y = lerpF(sh.y, ty, clampF(dt * 6f, 0f, 1f))
            sh.rot += sh.spin * dt * (1f + s.pokeT * 6f)
            g.save(); g.translate(sh.x, sh.y); g.rotate(sh.rot)
            fun v(n: Int) = (n * sh.tone).toInt()
            g.fs(rgba(v(98), v(94), v(88)))
            g.beginPath(); for (k in sh.xs.indices) g.lineTo(sh.xs[k], sh.ys[k]); g.closePath(); g.fill()
            g.ss(core(0.35f * glow)); g.lineWidth = 1f; g.stroke()
            g.fs(rgba(200, 195, 185, 0.22f)); g.beginPath(); g.moveTo(sh.xs[0], sh.ys[0]); g.lineTo(sh.xs[1], sh.ys[1]); g.lineTo(0f, 0f); g.closePath(); g.fill()
            g.restore()
        }
        g.save(); g.glow(core(0.9f), 10f + glow * 10f); g.fs(rgba(210, 240, 255, 0.9f * glow * s.blink))
        val ea = lookAngle(s, s.x, s.y, s.hd)
        val ex = s.x + cos(ea) * 5f
        val ey = s.y + sin(ea) * 5f - 2f
        val shut = if (s.sleepy > 0.6f) 0.4f else 1f
        for (sd in SIDES2) g.fillRect(ex + sd * 5f - 2.5f, ey - 0.9f * shut, 5f, 1.8f * shut)
        g.restore()
    }

    override fun face(g: Ctx, f: FaceFrame) {
        val cx = FACE_CX; val cy = FACE_CY
        g.fs(g.radial(cx, cy, 0f, cx, cy, 170f).addColorStop(0f, core(0.4f)).addColorStop(1f, core(0f))); g.dot(cx, cy, 170f)
        for ((i, sh) in shards.withIndex()) {
            val fa = (i - 1) / 12f * TAU
            val x = if (i == 0) cx else cx + cos(fa) * 110f
            val y = if (i == 0) cy + 100f else cy + sin(fa) * 125f
            val sc = if (i == 0) 2.4f else 3.6f
            g.save(); g.translate(x + sin(f.t * 1.3f + sh.ph) * 2f, y + cos(f.t * 1.1f + sh.ph) * 2f); g.scale(sc, sc)
            fun v(n: Int) = (n * sh.tone).toInt()
            g.fs(rgba(v(98), v(94), v(88))); g.beginPath(); for (k in sh.xs.indices) g.lineTo(sh.xs[k], sh.ys[k]); g.closePath(); g.fill()
            g.ss(core(0.35f)); g.lineWidth = 1f / sc; g.stroke()
            g.restore()
        }
        g.save(); g.glow(core(0.9f), 18f); g.fs(rgba(210, 240, 255, 0.95f))
        val lx = f.lx()
        for (sd in intArrayOf(-1, 1)) { g.beginPath(); g.moveTo(cx + sd * 24f + lx, cy - 30f); g.lineTo(cx + sd * 72f + lx, cy - 44f); g.lineTo(cx + sd * 70f + lx, cy - 44f + 14f * f.blink); g.lineTo(cx + sd * 26f + lx, cy - 30f + 6f * f.blink); g.closePath(); g.fill() }
        g.fillRect(cx - 45f, cy + 48f - f.mouth * 10f, 90f, 4f + f.mouth * 20f)
        g.restore()
    }
}
