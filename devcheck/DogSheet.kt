package com.critter.dogsheet

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.critter.prototype.BodyView
import com.critter.prototype.DogPose
import com.critter.prototype.IconSpot
import com.critter.prototype.Look
import com.critter.prototype.Mood
import com.critter.prototype.PokeTarget
import com.critter.prototype.Spot
import com.critter.prototype.VisitKind
import com.critter.prototype.VisitScene
import com.critter.prototype.VisitorMotion
import com.critter.prototype.drawDog
import com.critter.prototype.placeBody
import com.critter.prototype.planVisit
import com.critter.prototype.pokeNow
import com.critter.prototype.visitAt
import java.io.File
import kotlin.random.Random

// Draws the dog as SVG pictures from the app's own DogDrawing.kt and Visits.kt: a sheet of poses, and
// for every kind of visit a storyboard on a mock home screen the size of the Galaxy A15 (411 × 850 dp
// between the status and navigation bars). Run by devcheck/dogs.sh.

private const val W = 411f
private const val H = 850f

private fun dogSvg(pose: DogPose, side: Float): String {
    val scope = DrawScope(Size(side, side))
    scope.drawDog(pose)
    return scope.out.toString()
}

private fun poseSheet(species: com.critter.prototype.Species): String {
    val t = 1.3f
    fun p(label: String, pose: DogPose) = label to pose
    val poses = listOf(
        p("front sit", DogPose(Mood.Happy, t, 0f, 0f)),
        p("front sniff", DogPose(Mood.Happy, t, 0f, 0f, sniffing = true)),
        p("look around", DogPose(Mood.Happy, t, 0f, 0f, look = Look(-0.9f, -0.1f, 0f))),
        p("nap", DogPose(Mood.Napping, t, 0f, 0f)),
        p("bat cocked", DogPose(Mood.Happy, t, 0f, 0f, pawUp = 1f, bat = 0f, look = Look(-0.8f, -0.2f, 0f))),
        p("bat hit", DogPose(Mood.Happy, t, 0f, 0f, pawUp = 1f, bat = 1f, look = Look(-0.8f, -0.2f, 0f))),
        p("scratch", DogPose(Mood.Happy, t, 0f, 0f, scratch = 1f)),
        p("bow", DogPose(Mood.Excited, t, 0f, 0f, stretch = 1f)),
        p("shake", DogPose(Mood.Happy, t, 0f, 0f, shake = 1f)),
        p("roll 120", DogPose(Mood.Excited, t, 0f, 0f, roll = 120f, happyEyes = true)),
        p("spin", DogPose(Mood.Excited, t, 0f, 0f, circle = -0.5f)),
        p("side walk", DogPose(Mood.Happy, t, 0f, 0f, stride = 0.7f, turn = 1f)),
        p("side run", DogPose(Mood.Happy, t, 0f, 0f, stride = 0.7f, turn = 1f, running = true)),
        p("side sniff", DogPose(Mood.Happy, t, 0f, 0f, turn = 1f, sniffing = true)),
        p("swat half", DogPose(Mood.Happy, t, 0f, 0f, turn = 1f, reach = 0.5f)),
        p("swat hit", DogPose(Mood.Happy, t, 0f, 0f, turn = 1f, reach = 1f)),
        p("crouch", DogPose(Mood.Happy, t, 0f, 0f, turn = 1f, crouch = 1f)),
        p("leap", DogPose(Mood.Happy, t, 0f, 0f, turn = 1f, lift = 30f)),
        p("above walk", DogPose(Mood.Happy, t, 0f, 0f, stride = 0.7f, view = BodyView.Above)),
        p("above run", DogPose(Mood.Happy, t, 0f, 0f, stride = 1.6f, view = BodyView.Above, running = true)),
        p("above run 135", DogPose(Mood.Happy, t, 0f, 0f, stride = 1.6f, view = BodyView.Above, running = true, heading = 225f)),
        p("above sniff", DogPose(Mood.Happy, t, 0f, 0f, view = BodyView.Above, sniffing = true)),
        p("curled", DogPose(Mood.Napping, t, 0f, 0f, view = BodyView.Above, curled = true)),
        p("side tail wag", DogPose(Mood.Happy, t, 1f, 0f, turn = 1f)),
    )
    val cell = 200f
    val cols = 6
    val shown = poses.map { (label, pose) -> label to pose.copy(species = species) }
    val rows = (shown.size + cols - 1) / cols
    val sb = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${cols * cell}\" height=\"${rows * (cell + 20)}\">")
    sb.append("<rect width=\"100%\" height=\"100%\" fill=\"#EEF1F4\"/>")
    shown.forEachIndexed { i, (label, pose) ->
        val x = (i % cols) * cell
        val y = (i / cols) * (cell + 20)
        sb.append("<g transform=\"translate($x ${y + 20})\"><rect width=\"$cell\" height=\"$cell\" fill=\"none\" stroke=\"#ccc\"/>")
        sb.append(dogSvg(pose, cell))
        sb.append("</g><text x=\"${x + 6}\" y=\"${y + 15}\" font-size=\"14\" font-family=\"sans-serif\">$label</text>")
    }
    sb.append("</svg>")
    return sb.toString()
}

private fun moodSheet(): String {
    val moods = com.critter.prototype.Mood.entries
    val cell = 150f
    val sb = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${moods.size * cell}\" height=\"${3 * (cell + 18)}\">")
    sb.append("<rect width=\"100%\" height=\"100%\" fill=\"#EEF1F4\"/>")
    com.critter.prototype.Species.entries.forEachIndexed { row, species ->
        moods.forEachIndexed { col, mood ->
            val y = row * (cell + 18)
            sb.append("<g transform=\"translate(${col * cell} ${y + 18})\">")
            sb.append(dogSvg(DogPose(mood, 1.3f, 0.6f, 0f, species = species), cell))
            sb.append("</g><text x=\"${col * cell + 4}\" y=\"${y + 14}\" font-size=\"13\" font-family=\"sans-serif\">${species.label} ${mood.name}</text>")
        }
    }
    sb.append("</svg>")
    return sb.toString()
}

private val icons = listOf(55f, 138f, 221f, 304f).mapIndexed { i, x -> IconSpot("app$i", Spot(x / W, 666f / H, (x + 52f) / W, 718f / H)) }
private val clockBox = Spot(24f / W, 16f / H, 176f / W, 82f / H)
private val scene = VisitScene(aspect = H / W, clock = clockBox, icons = icons, appsTop = 662f / H)

/** The mock home screen, with the clock and icons wobbling by [wobble] if they're being pawed. */
private fun home(clockWobble: Float, iconKey: String?, iconWobble: Float): String {
    val sb = StringBuilder()
    val ccx = (clockBox.left + clockBox.right) / 2f * W
    val ccy = (clockBox.top + clockBox.bottom) / 2f * H
    sb.append("<g transform=\"translate(${clockWobble * 6f} 0) rotate(${clockWobble * 7f} $ccx $ccy)\">")
    sb.append("<rect x=\"24\" y=\"16\" width=\"152\" height=\"66\" fill=\"none\" stroke=\"#c8ccd2\" stroke-dasharray=\"3 3\"/>")
    sb.append("<text x=\"24\" y=\"72\" font-size=\"56\" font-weight=\"300\" font-family=\"sans-serif\" fill=\"#15181C\">12:34</text></g>")
    sb.append("<text x=\"24\" y=\"104\" font-size=\"18\" font-family=\"sans-serif\" fill=\"#15181C\">Friday, November 13</text>")
    sb.append("<text x=\"24\" y=\"126\" font-size=\"14\" font-family=\"sans-serif\" fill=\"#555\">Battery 80%</text>")
    val colors = listOf("#4F7CAC", "#E0524A", "#5BA672", "#F2C14E")
    icons.forEachIndexed { i, ic ->
        val x = ic.spot.left * W
        val y = ic.spot.top * H
        val w = if (ic.key == iconKey) iconWobble else 0f
        sb.append("<g transform=\"translate(${w * 5f} 0) rotate(${w * 12f} ${x + 26} ${y + 26})\"><rect x=\"$x\" y=\"$y\" width=\"52\" height=\"52\" rx=\"14\" fill=\"${colors[i]}\"/></g>")
    }
    sb.append("<rect x=\"24\" y=\"730\" width=\"363\" height=\"52\" rx=\"26\" fill=\"#15181C\" opacity=\"0.12\"/>")
    sb.append("<text x=\"44\" y=\"762\" font-size=\"16\" font-family=\"sans-serif\" fill=\"#15181C\" opacity=\"0.8\">Ask me to fetch something...</text>")
    for (i in 0..2) sb.append("<rect x=\"${24 + i * 125}\" y=\"794\" width=\"113\" height=\"40\" rx=\"20\" fill=\"#D5DCE6\"/>")
    return sb.toString()
}

private fun storyboard(kind: VisitKind, seed: Int, frames: Int, species: com.critter.prototype.Species = com.critter.prototype.Species.Dog): String {
    val visit = planVisit(Random(seed), kind, scene)
    val motion = VisitorMotion()
    val fw = W * 0.36f
    val fh = H * 0.36f
    val sb = StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"${frames * (fw + 6)}\" height=\"${fh + 24}\">")
    sb.append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>")
    sb.append("<text x=\"4\" y=\"16\" font-size=\"14\" font-family=\"sans-serif\">$kind (seed $seed, ${"%.1f".format(visit.seconds)} s)</text>")
    val dt = 1f / 30f
    var t = 0f
    val times = (0 until frames).map { 0.2f + (visit.seconds - 0.4f) * it / (frames - 1) }
    var next = 0
    while (next < frames) {
        val pose = visitAt(visit, t)
        motion.advance(pose, dt, sleepy = kind.sleepy)
        if (t >= times[next]) {
            val dog = motion.dogPose(pose, kind.sleepy, species)
            val place = placeBody(pose, W, H)
            val wobble = pokeNow(pose)
            val clockW = if (pose.poke?.target == PokeTarget.Clock) wobble else 0f
            val iconKey = if (pose.poke?.target == PokeTarget.Icon) pose.poke?.key else null
            val px = place.pivotX * W
            val py = place.pivotY * W
            val body = "<g transform=\"translate(${place.translationX} ${place.translationY}) translate($px $py) rotate(${place.rotation}) scale(${place.scale}) translate(${-px} ${-py})\">" +
                dogSvg(dog, W) + "</g>"
            val clipH = (visit.hideBelow ?: 1f) * H
            val clipped = "<clipPath id=\"a$next\"><rect width=\"$W\" height=\"$clipH\"/></clipPath><g clip-path=\"url(#a$next)\">$body</g>"
            sb.append("<g transform=\"translate(${next * (fw + 6)} 22) scale(0.36)\">")
            sb.append("<rect width=\"$W\" height=\"$H\" fill=\"#EEF1F4\"/>")
            if (!visit.front) sb.append(clipped)
            sb.append(home(clockW, iconKey, wobble))
            if (visit.front) sb.append(clipped)
            sb.append("<text x=\"8\" y=\"${H - 4}\" font-size=\"26\" font-family=\"sans-serif\" fill=\"#888\">${"%.1f".format(t)}s ${pose.doing}</text>")
            sb.append("<rect width=\"$W\" height=\"$H\" fill=\"none\" stroke=\"#999\" stroke-width=\"3\"/></g>")
            next++
        }
        t += dt
    }
    sb.append("</svg>")
    return sb.toString()
}

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "dogs")
    out.mkdirs()
    for (species in com.critter.prototype.Species.entries) File(out, "poses-${species.id}.svg").writeText(poseSheet(species))
    // A sheet of moods, side by side for every body, for the play area.
    File(out, "moods.svg").writeText(moodSheet())
    val seed = args.getOrNull(1)?.toInt() ?: 3
    val frames = args.getOrNull(2)?.toInt() ?: 8
    val species = com.critter.prototype.Species.byId(args.getOrNull(3))
    for (kind in VisitKind.entries) File(out, "visit_${kind.name}.svg").writeText(storyboard(kind, seed, frames, species))
    println("Drew the poses and ${VisitKind.entries.size} visits in $out")
}
