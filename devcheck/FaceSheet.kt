package com.critter.facesheet

import com.critter.prototype.FacePose
import com.critter.prototype.FaceState
import com.critter.prototype.faceCheer
import com.critter.prototype.FaceStyle
import com.critter.prototype.Mark
import com.critter.prototype.Pt
import com.critter.prototype.faceMarks
import java.io.File

// Draws every face style in every state as SVG pictures, the same marks FaceView.kt draws on the
// phone, so they can be looked at in Claude's workspace. Run by devcheck/faces.sh.

private fun hex(c: Long) = "#%06X".format(c and 0xFFFFFF)

private fun pathData(contours: List<List<Pt>>, closed: Boolean, dx: Float, dy: Float) = contours.joinToString(" ") { c ->
    c.mapIndexed { i, p -> (if (i == 0) "M" else "L") + "%.1f %.1f".format(p.x + dx, p.y + dy) }.joinToString("") + if (closed) "Z" else ""
}

fun svg(style: FaceStyle, pose: FacePose, size: Int): String {
    val sb = StringBuilder()
    sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 200 200\" width=\"$size\" height=\"$size\">")
    sb.append("<rect width=\"200\" height=\"200\" rx=\"48\" fill=\"${hex(style.ground)}\"/>")
    val s = pose.scale
    sb.append("<g opacity=\"${pose.alpha}\" transform=\"translate(100 100) scale($s) translate(-100 -100)\">")
    var clipId = 0
    var glowId = 0
    for (m in faceMarks(style, pose)) when (m) {
        is Mark.Shape -> {
            val d = pathData(m.contours, m.closed, m.dx, m.dy)
            val fill = m.fill?.let { hex(it) } ?: "none"
            val stroke = m.stroke?.let { "stroke=\"${hex(it)}\" stroke-width=\"${m.width}\" stroke-linecap=\"round\" stroke-linejoin=\"round\"" } ?: ""
            sb.append("<path d=\"$d\" fill=\"$fill\" $stroke opacity=\"${m.alpha}\" fill-rule=\"nonzero\"/>")
        }
        is Mark.Dot -> {
            var clip = ""
            m.clip?.let {
                clipId++
                sb.append("<clipPath id=\"c$clipId\"><path d=\"${pathData(listOf(it), true, 0f, 0f)}\"/></clipPath>")
                clip = "clip-path=\"url(#c$clipId)\""
            }
            val fill = m.fill?.let { hex(it) } ?: "none"
            val stroke = m.stroke?.let { "stroke=\"${hex(it)}\" stroke-width=\"${m.width}\"" } ?: ""
            sb.append("<circle cx=\"${m.x}\" cy=\"${m.y}\" r=\"${m.r}\" fill=\"$fill\" $stroke opacity=\"${m.alpha}\" $clip/>")
        }
        is Mark.Glow -> {
            glowId++
            sb.append("<defs><radialGradient id=\"g$glowId\"><stop offset=\"0\" stop-color=\"${hex(m.color)}\"/><stop offset=\"1\" stop-color=\"${hex(m.color)}\" stop-opacity=\"0\"/></radialGradient></defs>")
            sb.append("<circle cx=\"${m.x}\" cy=\"${m.y}\" r=\"${m.r}\" fill=\"url(#g$glowId)\" opacity=\"${m.alpha}\"/>")
        }
    }
    sb.append("</g></svg>")
    return sb.toString()
}

/**
 * One sheet of every style (rows) in a few states (columns) at a personality's [cheer], so the wider
 * and flatter smiles can be checked by eye. Tempo only changes timing, so it isn't drawn.
 */
fun cheerSheet(cheer: Float, label: String): String {
    val states = listOf(FaceState.Rest, FaceState.Attention, FaceState.Talking, FaceState.Happy, FaceState.Charging)
    val cell = 150
    val sb = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${states.size * cell}\" height=\"${FaceStyle.entries.size * cell + 24}\">")
    sb.append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>")
    sb.append("<text x=\"4\" y=\"17\" font-size=\"15\" font-family=\"sans-serif\">$label: " + states.joinToString(", ") { it.name } + "</text>")
    FaceStyle.entries.forEachIndexed { row, style ->
        states.forEachIndexed { col, state ->
            val pose = FacePose()
            pose.cheer = cheer
            pose.settle(state)
            val inner = svg(style, pose, cell - 6).replace("<?xml version=\"1.0\" encoding=\"UTF-8\"?>", "")
            sb.append("<g transform=\"translate(${col * cell + 3} ${row * cell + 27})\">$inner</g>")
        }
    }
    sb.append("</svg>")
    return sb.toString()
}

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "faces")
    out.mkdirs()
    var n = 0
    for (state in FaceState.entries) {
        for (style in FaceStyle.entries) {
            val pose = FacePose()
            pose.settle(state)
            repeat(3) { pose.step(state, 0.11f) }
            for (size in listOf(200, 48)) {
                File(out, "${state.name}-${style.id}-$size.svg").writeText(svg(style, pose, size))
                n++
            }
        }
    }
    for (p in com.critter.prototype.Personality.entries) {
        File(out, "cheer-${p.id}.svg").writeText(cheerSheet(p.faceCheer, p.label))
        n++
    }
    println("FACES: wrote $n pictures to $out")
}
