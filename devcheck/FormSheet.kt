package com.critter.formsheet

import com.critter.prototype.Ctx
import com.critter.prototype.Form
import com.critter.prototype.PenInk
import com.critter.prototype.PathOp
import com.critter.prototype.Pen
import com.critter.prototype.Presence
import com.critter.prototype.RoamBox
import com.critter.prototype.RoamWorld
import com.critter.prototype.Roamer
import com.critter.prototype.newArt
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Draws every form (Forms*.kt) as SVG, the way the phone would, for checking by eye in Claude's
// workspace: each one on its own background, after running the real engine (Roam.kt) for a while, in
// three moments: on the move, stopped and looking at a finger, and asleep. Run by devcheck/forms.sh.

/** An affine transform: x' = a x + c y + e, y' = b x + d y + f. */
private data class M(val a: Float, val b: Float, val c: Float, val d: Float, val e: Float, val f: Float) {
    fun times(o: M) = M(a * o.a + c * o.b, b * o.a + d * o.b, a * o.c + c * o.d, b * o.c + d * o.d, a * o.e + c * o.f + e, b * o.e + d * o.f + f)
    fun svg() = "matrix($a $b $c $d $e $f)"
}

private fun hex(argb: Int) = "#%06X".format(argb and 0xFFFFFF)
private fun alphaOf(argb: Int) = ((argb ushr 24) and 0xFF) / 255f

private var nextPen = 0

class SvgPen : Pen {
    val out = StringBuilder()
    private val defs = StringBuilder()
    private var m = M(1f, 0f, 0f, 1f, 0f, 0f)
    private val stack = ArrayList<Pair<M, Int>>()
    private var openClips = 0
    private var ids = 0
    private val prefix = "p${nextPen++}_"

    override fun save() { stack += m to openClips; openClips = 0 }
    override fun restore() {
        repeat(openClips) { out.append("</g>") }
        val (sm, sc) = stack.removeLast(); m = sm; openClips = sc
    }
    override fun translate(x: Float, y: Float) { m = m.times(M(1f, 0f, 0f, 1f, x, y)) }
    override fun rotate(radians: Float) { val c = cos(radians); val s = sin(radians); m = m.times(M(c, s, -s, c, 0f, 0f)) }
    override fun scale(sx: Float, sy: Float) { m = m.times(M(sx, 0f, 0f, sy, 0f, 0f)) }

    private fun d(path: List<PathOp>): String {
        val sb = StringBuilder()
        for (op in path) when (op) {
            is PathOp.Move -> sb.append("M${op.x} ${op.y} ")
            is PathOp.Line -> sb.append("L${op.x} ${op.y} ")
            is PathOp.Quad -> sb.append("Q${op.cx} ${op.cy} ${op.x} ${op.y} ")
            is PathOp.Cubic -> sb.append("C${op.c1x} ${op.c1y} ${op.c2x} ${op.c2y} ${op.x} ${op.y} ")
            is PathOp.Close -> sb.append("Z ")
            is PathOp.Oval -> {
                val n = 32
                for (i in 0..n) {
                    val a = i * 6.2831855f / n
                    val px = cos(a) * op.rx; val py = sin(a) * op.ry
                    val x = op.cx + px * cos(op.rotation) - py * sin(op.rotation)
                    val y = op.cy + px * sin(op.rotation) + py * cos(op.rotation)
                    sb.append(if (i == 0) "M$x $y " else "L$x $y ")
                }
                sb.append("Z ")
            }
        }
        return sb.toString()
    }

    override fun clip(path: List<PathOp>) {
        val id = "${prefix}c${ids++}"
        defs.append("<clipPath id=\"$id\"><path transform=\"${m.svg()}\" d=\"${d(path)}\"/></clipPath>")
        out.append("<g clip-path=\"url(#$id)\">")
        openClips++
    }

    private fun paint(ink: PenInk): Pair<String, Float> = when (ink) {
        is PenInk.Solid -> hex(ink.argb) to alphaOf(ink.argb)
        is PenInk.Linear -> {
            val id = "${prefix}g${ids++}"
            defs.append("<linearGradient id=\"$id\" gradientUnits=\"userSpaceOnUse\" x1=\"${ink.x0}\" y1=\"${ink.y0}\" x2=\"${ink.x1}\" y2=\"${ink.y1}\">")
            for (i in ink.stops.indices) defs.append("<stop offset=\"${ink.stops[i]}\" stop-color=\"${hex(ink.colors[i])}\" stop-opacity=\"${alphaOf(ink.colors[i])}\"/>")
            defs.append("</linearGradient>")
            "url(#$id)" to 1f
        }
        is PenInk.Radial -> {
            val id = "${prefix}g${ids++}"
            defs.append("<radialGradient id=\"$id\" gradientUnits=\"userSpaceOnUse\" cx=\"${ink.cx}\" cy=\"${ink.cy}\" r=\"${ink.r}\">")
            for (i in ink.stops.indices) defs.append("<stop offset=\"${ink.stops[i]}\" stop-color=\"${hex(ink.colors[i])}\" stop-opacity=\"${alphaOf(ink.colors[i])}\"/>")
            defs.append("</radialGradient>")
            "url(#$id)" to 1f
        }
    }

    override fun draw(path: List<PathOp>, ink: PenInk, alpha: Float, stroke: Float, round: Boolean, glowColor: Int, glowBlur: Float, additive: Boolean) {
        val (p, a) = paint(ink)
        val op = a * alpha
        if (op <= 0.003f) return
        val style = if (stroke > 0f) "fill=\"none\" stroke=\"$p\" stroke-width=\"$stroke\" stroke-linecap=\"${if (round) "round" else "butt"}\" stroke-linejoin=\"round\" stroke-opacity=\"$op\""
        else "fill=\"$p\" fill-opacity=\"$op\""
        // The glow (0.27.5), as Android draws a shadow layer: the shape blurred in the glow colour, under the
        // shape, at no offset. Android turns a shadow radius into a blur of radius * 0.577 + 0.5.
        val glowA = alphaOf(glowColor) * alpha
        val filter = if (glowBlur > 0f && glowA > 0.003f) {
            val id = "${prefix}f${ids++}"
            val sigma = glowBlur * 0.57735f + 0.5f
            defs.append("<filter id=\"$id\" filterUnits=\"userSpaceOnUse\" x=\"-2000\" y=\"-2000\" width=\"4000\" height=\"4000\">" +
                "<feGaussianBlur in=\"SourceAlpha\" stdDeviation=\"$sigma\" result=\"b\"/>" +
                "<feFlood flood-color=\"${hex(glowColor)}\" flood-opacity=\"$glowA\"/>" +
                "<feComposite in2=\"b\" operator=\"in\" result=\"s\"/>" +
                "<feMerge><feMergeNode in=\"s\"/><feMergeNode in=\"SourceGraphic\"/></feMerge></filter>")
            " filter=\"url(#$id)\""
        } else ""
        out.append("<path transform=\"${m.svg()}\" d=\"${d(path)}\" $style$filter/>")
    }

    fun svg(w: Float, h: Float, scale: Float) =
        "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${w * scale}\" height=\"${h * scale}\" viewBox=\"0 0 $w $h\"><defs>$defs</defs>$out</svg>"
}

private val world = RoamWorld(h = 844f, clock = RoamBox(28f, 58f, 190f, 90f), apps = RoamBox(40f, 700f, 310f, 48f), ask = RoamBox(20f, 768f, 350f, 50f))

/** Runs the engine until it's in the middle of the screen in [state], then draws one frame. */
private fun frame(form: Form, seed: Long, state: String): String {
    val rnd = Random(seed)
    val s = Roamer(seed, form.temper, Presence.Often)
    s.lookedBack()
    if (state == "asleep") s.energy = 0.05f
    val art = newArt(form, rnd)!!
    val pen = SvgPen()
    val g = Ctx(NullPenHolder.pen)
    // Warm up with drawing switched off (most forms keep a little state, like ripples).
    val warm = Ctx(com.critter.prototype.NoPen())
    var t = 0f
    val dt = 1f / 30f
    fun inView() = s.x in 60f..330f && s.y in 180f..640f
    var found = false
    while (t < 240f) {
        s.update(dt, world)
        art.body(warm, s, dt)
        t += dt
        val ok = when (state) {
            "moving" -> inView() && s.speed > 40f && t > 6f
            "looking" -> inView() && s.speed < 20f && t > 6f
            else -> s.sleepy > 0.9f && s.x in 30f..360f && s.y in 30f..800f
        }
        if (ok) { found = true; break }
    }
    if (state == "looking") { s.tap(s.x + 80f, s.y - 60f, world); repeat(8) { s.update(dt, world); art.body(warm, s, dt) } }
    val c = Ctx(pen)
    // A small window around it, at twice the size, on its own background.
    pen.translate(-(s.x - 100f), -(s.y - 100f))
    art.den(c, s, 390f, 844f)
    art.body(c, s, dt)
    val note = if (found) "" else " (not reached)"
    return "<g><text x=\"4\" y=\"14\" font-size=\"11\" fill=\"#888\">${form.label} · $state$note</text>" +
        "<g transform=\"translate(0 18)\">" + pen.svg(200f, 200f, 1f) + "</g></g>"
}

/** The body's own talking face, mid-word, on its own background. */
private fun faceFrame(form: Form, seed: Long, mouth: Float): String {
    val art = newArt(form, Random(seed))!!
    val pen = SvgPen()
    val c = Ctx(pen)
    val s = Roamer(seed)
    pen.scale(200f / 440f, 200f / 440f)
    pen.translate(-(195f - 220f), -(370f - 220f))
    art.den(c, s, 390f, 844f)
    art.face(c, com.critter.prototype.FaceFrame(1.3f, 1f, mouth, null))
    return "<g><text x=\"4\" y=\"14\" font-size=\"11\" fill=\"#888\">${form.label} · face</text><g transform=\"translate(0 18)\">" + pen.svg(200f, 200f, 1f) + "</g></g>"
}

private object NullPenHolder { val pen = com.critter.prototype.NoPen() }

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "forms" })
    out.mkdirs()
    val seed = args.getOrElse(1) { "5" }.toLong()
    val forms = Form.entries.filter { it != Form.Classic }
    // One sheet per eight forms, three moments each.
    for ((page, chunk) in forms.chunked(8).withIndex()) {
        val sb = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${4 * 210}\" height=\"${chunk.size * 225}\" style=\"background:#fff\">")
        for ((row, form) in chunk.withIndex()) {
            for ((col, state) in listOf("moving", "looking", "asleep").withIndex()) {
                sb.append("<g transform=\"translate(${col * 210} ${row * 225})\">").append(frame(form, seed + row, state)).append("</g>")
            }
            sb.append("<g transform=\"translate(${3 * 210} ${row * 225})\">").append(faceFrame(form, seed + row, 0.6f)).append("</g>")
        }
        sb.append("</svg>")
        File(out, "forms-${page + 1}.svg").writeText(sb.toString())
    }
    println("FORMS: drew ${forms.size} forms into $out")
}
