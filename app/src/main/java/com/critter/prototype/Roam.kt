package com.critter.prototype

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// How the critter moves about its space on its own (from 0.26), replacing the shuffled deck of twenty
// visits. Nothing is on a timer. It has wants (energy, curiosity, playfulness) that rise and fall as it
// goes, and each time it finishes something it weighs everything it could do next: what, where, how fast
// and by which route, against what it did lately, with some chance. So the same thing rarely comes twice,
// and two critters with different temperaments behave differently. It shows up when you look (the home
// screen coming back) and wanders off for a while between. The same engine drives every body; the
// sketches on the "Looks and Behavior Hunt" canvas run it in a web page.
//
// Units: the space is 390 wide (the sketches' phone), as tall as the screen makes it. No Android code
// in here, so the logic tests cover it.

/** The design width the forms are drawn at. The screen scales it to fit. */
const val ROAM_WIDTH = 390f

/** A box on the screen, in roam units. */
data class RoamBox(val x: Float, val y: Float, val w: Float, val h: Float)

/** Things on the home screen it can go and look at. Null when not there. */
data class RoamWorld(
    val h: Float,
    val clock: RoamBox? = null,
    val apps: RoamBox? = null,
    val ask: RoamBox? = null,
) {
    val w: Float get() = ROAM_WIDTH

    /** The lowest it wanders: above the pinned apps, or most of the way down. */
    val floor: Float get() = (apps?.y ?: ask?.y ?: (h * 0.83f)) - 30f
}

enum class RoamMark(val label: String) { Clock("the clock"), Apps("the pinned apps"), Ask("the ask bar") }

/** What its body is doing at a moment, for the drawing. */
enum class RoamPose { Move, Sniff, Watch, Sleep, Stretch, Hidden }

/** Its temperament: how much each want counts. 1 is average. Each form has its own (Forms.kt). */
data class Temperament(
    val curious: Float = 1f,
    val social: Float = 0.7f,
    val play: Float = 0.8f,
    val rest: Float = 1f,
    val boldness: Float = 0.8f,
    val pace: Float = 1f,
) {
    /** The same temperament, nudged by the owner's choice of personality and by this critter's own seed. */
    fun withVoice(voice: Personality, seed: Long): Temperament {
        val r = Random(seed)
        fun j() = 0.88f + r.nextFloat() * 0.24f
        val (pace, social, play) = when (voice) {
            Personality.Calm -> Triple(0.85f, 0.85f, 0.7f)
            Personality.Bouncy -> Triple(1.15f, 1.15f, 1.25f)
            Personality.Dry -> Triple(0.95f, 0.8f, 0.85f)
        }
        return copy(
            curious = curious * j() * (if (voice == Personality.Dry) 1.15f else 1f),
            social = (this.social * social * j()).coerceAtMost(1.3f),
            play = this.play * play * j(),
            rest = rest * j(),
            boldness = boldness * j(),
            pace = this.pace * pace * j(),
        )
    }
}

/** How often it comes by (Controls → Looks). Sets how readily it leaves, and for how long. */
enum class Presence(val id: String, val label: String, val leave: Float, val awayMin: Float, val awayMax: Float) {
    Often("often", "Often", 0f, 4f, 12f),
    Sometimes("sometimes", "Now and then", 0.25f, 15f, 45f),
    Rarely("rarely", "Rarely", 0.6f, 45f, 150f),
    ;

    companion object {
        fun byId(id: String?): Presence = entries.firstOrNull { it.id == id } ?: Sometimes
    }
}

class RoamPt(var x: Float, var y: Float)

/** One leg of a plan: go to x, y (null: stay where it is), then stay for [dwell] seconds. */
class RoamStep(
    var x: Float?,
    var y: Float?,
    val speed: Float,
    val hesitate: Float = 0f,
    val dwell: Float = 0f,
    val pose: RoamPose = RoamPose.Move,
    val poke: RoamMark? = null,
)

private class Manner(val id: String, val label: String, val speed: Float, val hesitate: Float)

private val manners = listOf(
    Manner("amble", "unhurried", 0.55f, 0.15f),
    Manner("brisk", "briskly", 1.05f, 0.05f),
    Manner("dart", "in a dart", 2.1f, 0f),
    Manner("wary", "warily", 0.42f, 0.6f),
    Manner("drift", "drifting", 0.32f, 0f),
)

private val routes = listOf("straight", "in an arc", "along the wall", "meandering")

private enum class Side { Left, Right, Top, Bottom }

/** Something it weighed doing, and how much it wanted to. */
class RoamChoice(val verb: String, val target: String, val score: Float)

class Roamer(seed: Long, var temper: Temperament = Temperament(), var presence: Presence = Presence.Sometimes) {
    private val r = Random(seed)
    fun rnd(): Float = r.nextFloat()
    private fun <T> pick(list: List<T>): T = list[r.nextInt(list.size)]

    // Where it is and how it's going. Everything the drawing reads is public.
    var x = -70f
    var y = 300f
    var vx = 0f
    var vy = 0f
    var hd = 0f
    var speed = 0f
    var t = 0f
    var energy = 0.75f
    var alert = 0f
    var sleepy = 0f
    var curious = 0.5f + rnd() * 0.3f
    var play = 0.4f + rnd() * 0.3f
    var blink = 1f

    /**
     * How much the owner is about (0.27): up when they come back to the home screen or touch it, sliding
     * back down over a few minutes when the phone just sits there. Busy owner: it's around more and stays
     * away less; idle phone: it wanders off more and stays away longer.
     */
    var company = 0.6f
        private set

    var pose = RoamPose.Hidden
        private set
    var look: RoamPt? = null
        private set
    var lookT = 0f
        private set
    var pokeAt: RoamMark? = null
        private set
    var pokeT = 0f
        private set

    /** Where it's been, newest last: bodies with length (Ink, the dragon, the koi) follow it. */
    val hist = ArrayDeque<RoamPt>()

    /** What it's doing, in words, for Controls and the sketches. */
    var thought = "settling in"
        private set

    /** What it weighed last time, best first. */
    var weighed: List<RoamChoice> = emptyList()
        private set

    /** Every different combination of what, where, how and which way it has chosen, with how often. */
    val combos = LinkedHashMap<String, Int>()

    private var plan: MutableList<RoamStep>? = null
    private var step = 0
    private var dwell = 0f
    private var pause = 0f
    private var justLooked = 0f
    // The screen's height last seen, so "out of sight" covers leaving off the bottom too.
    private var seenH = 844f
    private var sinceArrived = 0
    private val recent = ArrayDeque<Pair<String, String>>()
    private val blinkSeed = r.nextInt(7)

    /** True while it's out of sight, waiting to come back. Little needs drawing then. */
    val away: Boolean
        get() {
            val st = plan?.getOrNull(step) ?: return false
            return st.pose == RoamPose.Hidden && (x < -40f || x > ROAM_WIDTH + 40f || y < -40f || y > seenH + 40f)
        }

    init {
        for (i in 0 until 60) hist.addLast(RoamPt(x - i * 2f, y))
    }

    /** The home screen just came back into view: it comes to see you (or peeks in). */
    fun lookedBack() {
        justLooked = 1f
        plan = null
        noticed(0.3f)
    }

    /** The owner did something: it's more likely to be around for a while. */
    fun noticed(amount: Float) {
        company = clampF(company + amount, 0f, 1f)
    }

    /** A finger touched the screen at x, y. It looks up; it may come over, or keep its distance. */
    fun tap(tx: Float, ty: Float, world: RoamWorld) {
        look = RoamPt(tx, ty)
        lookT = 2.8f
        alert = 1f
        sleepy = min(sleepy, 0.3f)
        noticed(0.35f)
        val roll = rnd()
        if (away || roll < 0.6f + temper.social * 0.3f) {
            // Out of sight, a touch calls it back in (quickly: it was called); on screen, it usually comes to see.
            val pace = if (away) manners[2].speed else manners[1].speed
            plan = mutableListOf(
                // Beside the finger, not under it, so it can be seen.
                RoamStep(clampF(tx + (if (tx < world.w / 2f) 36f else -36f), 24f, world.w - 24f), clampF(ty + 34f, 40f, world.h - 40f), pace),
                RoamStep(null, null, pace, dwell = 2.5f, pose = RoamPose.Watch),
            )
            step = 0
            thought = "came to see what you touched"
        } else if (roll > 1f - (0.6f - temper.boldness).coerceAtLeast(0f) * 0.5f) {
            val a = atan2(y - ty, x - tx)
            plan = mutableListOf(
                RoamStep(clampF(x + cos(a) * 140f, 20f, world.w - 20f), clampF(y + sin(a) * 140f, 30f, world.h - 30f), manners[2].speed),
                RoamStep(null, null, manners[2].speed, dwell = 1f, pose = RoamPose.Watch),
            )
            step = 0
            thought = "startled, and kept its distance"
        } else {
            thought = "looked up at your finger"
        }
    }

    /** Anywhere on the screen: it isn't kept to a box (0.27). */
    private fun spotIn(world: RoamWorld) = RoamPt(36f + rnd() * (world.w - 72f), 50f + rnd() * max(60f, world.h - 130f))

    private fun near(m: RoamMark, world: RoamWorld): RoamPt {
        val box = when (m) {
            RoamMark.Clock -> world.clock
            RoamMark.Apps -> world.apps
            RoamMark.Ask -> world.ask
        } ?: return spotIn(world)
        return if (m == RoamMark.Clock) {
            if (rnd() < 0.5f) RoamPt(box.x + rnd() * box.w, box.y + box.h + 18f)
            else RoamPt(min(world.w - 20f, box.x + box.w + 26f), box.y + 20f + rnd() * max(10f, box.h - 30f))
        } else {
            RoamPt(box.x + 10f + rnd() * max(10f, box.w - 20f), box.y - 26f)
        }
    }

    /** Just past an edge of the screen, out of sight. [along] runs down the screen for the sides. */
    private fun edgeOut(side: Side, along: Float, world: RoamWorld) = when (side) {
        Side.Left -> RoamPt(-70f, along)
        Side.Right -> RoamPt(world.w + 70f, along)
        Side.Top -> RoamPt(along / world.h * world.w, -70f)
        Side.Bottom -> RoamPt(along / world.h * world.w, world.h + 70f)
    }

    private fun edgeIn(side: Side, along: Float, world: RoamWorld) = when (side) {
        Side.Left -> RoamPt(16f, along)
        Side.Right -> RoamPt(world.w - 16f, along)
        Side.Top -> RoamPt(along / world.h * world.w, 18f)
        Side.Bottom -> RoamPt(along / world.h * world.w, world.h - 24f)
    }

    private val sides = listOf(Side.Left, Side.Right, Side.Top, Side.Bottom, Side.Left, Side.Right)

    private fun along(world: RoamWorld) = 60f + rnd() * max(80f, world.h - 120f)

    private fun route(fromX: Float, fromY: Float, to: RoamPt, path: String, world: RoamWorld): List<RoamPt> = when (path) {
        "in an arc" -> {
            val mx = (fromX + to.x) / 2f
            val my = (fromY + to.y) / 2f
            val dx = to.x - fromX
            val dy = to.y - fromY
            val d = max(1f, hypot(dx, dy))
            val bend = (if (rnd() < 0.5f) -1f else 1f) * (60f + rnd() * 110f)
            listOf(RoamPt(clampF(mx - dy / d * bend, 20f, world.w - 20f), clampF(my + dx / d * bend, 30f, world.h - 30f)), to)
        }
        "along the wall" -> {
            val dl = fromX
            val dr = world.w - fromX
            val dt = fromY
            val db = world.h - fromY
            val m = minOf(minOf(dl, dr), minOf(dt, db))
            if (m == dt) listOf(RoamPt(fromX, 16f), RoamPt(to.x, 16f), to)
            else if (m == db) listOf(RoamPt(fromX, world.h - 20f), RoamPt(to.x, world.h - 20f), to)
            else {
                val wx = if (m == dl) 14f else world.w - 14f
                listOf(RoamPt(wx, fromY), RoamPt(wx, to.y), to)
            }
        }
        "meandering" -> listOf(
            RoamPt(lerpF(fromX, to.x, 0.33f) + (rnd() - 0.5f) * 140f, lerpF(fromY, to.y, 0.33f) + (rnd() - 0.5f) * 140f),
            RoamPt(lerpF(fromX, to.x, 0.66f) + (rnd() - 0.5f) * 140f, lerpF(fromY, to.y, 0.66f) + (rnd() - 0.5f) * 140f),
            to,
        )
        else -> listOf(to)
    }

    private class Option(val verb: String, val target: String, val want: Float, val build: () -> Pair<RoamPt, List<RoamStep>>) {
        var score = 0f
    }

    /** Everything it might do next, with a reason to do it. The scores are wants, not rules. */
    private fun options(world: RoamWorld): List<Option> {
        val o = ArrayList<Option>()
        val tired = 1f - energy
        val p = temper
        // The longer it's been around since it came, the more it thinks of going. Less so when it comes by often.
        val restless = sinceArrived * 0.12f * (0.5f + presence.leave * 2f) * (1.5f - company)
        val idle = 1f - company
        o += Option("wander", "somewhere", 0.35f + play * 0.35f) { spotIn(world) to emptyList() }
        for (m in RoamMark.entries) {
            val box = when (m) { RoamMark.Clock -> world.clock; RoamMark.Apps -> world.apps; RoamMark.Ask -> world.ask }
            if (box == null) continue
            o += Option("investigate", m.label, 0.25f + curious * 0.8f * p.curious) {
                near(m, world) to listOf(RoamStep(null, null, 1f, dwell = 1.2f + rnd() * 2f, pose = RoamPose.Sniff, poke = m))
            }
        }
        world.clock?.let { c ->
            o += Option("circle", "the clock", 0.12f + play * 0.6f * p.play) {
                val cx = c.x + c.w / 2f
                val cy = c.y + c.h / 2f
                val a0 = rnd() * TAU
                val pts = (0..7).map { i -> RoamPt(clampF(cx + cos(a0 + i * 0.9f) * 120f, 14f, world.w - 14f), clampF(cy + sin(a0 + i * 0.9f) * 84f, 16f, world.floor)) }
                pts[0] to pts.drop(1).map { RoamStep(it.x, it.y, 1f) }
            }
        }
        o += Option("peek", "from the edge", 0.18f + (1f - p.social).coerceAtLeast(0f) * 0.45f + curious * 0.2f) {
            val out = edgeOut(pick(sides), along(world), world)
            val back = edgeIn(pick(sides), along(world), world)
            out to listOf(
                RoamStep(null, null, 1f, dwell = 1f + rnd() * 3f, pose = RoamPose.Hidden),
                RoamStep(back.x, back.y, 0.5f),
                RoamStep(null, null, 0.5f, dwell = 1.5f + rnd() * 2f, pose = RoamPose.Watch),
            )
        }
        o += Option("spin", "in place", 0.08f + play * 0.35f * p.play) {
            val pts = (1..8).map { i -> RoamPt(x + cos(i * 0.8f) * 26f, y + sin(i * 0.8f) * 26f) }
            pts[0] to pts.drop(1).map { RoamStep(it.x, it.y, 1.6f) }
        }
        o += Option("stretch", "where it is", 0.08f + tired * 0.2f) {
            RoamPt(x, y) to listOf(RoamStep(null, null, 1f, dwell = 1.6f + rnd(), pose = RoamPose.Stretch))
        }
        if (justLooked > 0f) {
            o += Option("greet", "you", 0.9f + p.social * 1.2f) {
                RoamPt(120f + rnd() * 150f, clampF(world.h * 0.45f + rnd() * 120f, 200f, world.floor)) to
                    listOf(RoamStep(null, null, 1f, dwell = 2.2f, pose = RoamPose.Watch))
            }
        }
        val restAt = pick(listOf("beside the clock", "in a corner", "along the top", "above the apps"))
        o += Option("rest", restAt, 0.05f + tired * 1.2f * p.rest + idle * 0.3f) {
            val to = when (restAt) {
                "beside the clock" -> world.clock?.let { RoamPt(min(world.w - 26f, it.x + it.w + 30f), it.y + it.h * 0.6f) } ?: spotIn(world)
                "in a corner" -> pick(listOf(RoamPt(26f, world.floor - 10f), RoamPt(world.w - 26f, world.floor - 10f), RoamPt(world.w - 28f, 30f)))
                "along the top" -> RoamPt(60f + rnd() * (world.w - 120f), 22f)
                else -> RoamPt(60f + rnd() * (world.w - 120f), world.floor - 4f)
            }
            to to listOf(RoamStep(null, null, 1f, dwell = 6f + rnd() * 9f, pose = RoamPose.Sleep))
        }
        o += Option("leave", "for a while", 0.06f + (1f - p.social).coerceAtLeast(0f) * 0.25f + presence.leave + restless + idle * 0.4f) {
            // Away longer when the phone is just sitting there, shorter when the owner is busy with it.
            val away = (presence.awayMin + rnd() * (presence.awayMax - presence.awayMin)) * lerpF(2.5f, 0.4f, company)
            edgeOut(pick(sides), along(world), world) to listOf(RoamStep(null, null, 1f, dwell = away, pose = RoamPose.Hidden))
        }
        return o
    }

    private fun choose(world: RoamWorld) {
        val list = options(world)
        for (k in list) {
            var w = k.want
            if (recent.takeLast(2).any { it.first == k.verb }) w *= 0.4f
            if (recent.takeLast(6).any { it.first == k.verb && it.second == k.target }) w *= 0.35f
            k.score = w * (0.65f + rnd() * 0.7f)
        }
        val sorted = list.sortedByDescending { it.score }
        weighed = sorted.take(4).map { RoamChoice(it.verb, it.target, it.score) }
        val top = sorted.first()
        val (to, act) = top.build()
        val manner = when (top.verb) {
            "rest" -> pick(listOf(manners[0], manners[4]))
            else -> pick(manners)
        }
        val path = if (top.verb == "spin" || top.verb == "stretch") "straight" else pick(routes)
        val pts = route(x, y, to, path, world)
        val steps = ArrayList<RoamStep>()
        for (pt in pts) steps += RoamStep(pt.x, pt.y, manner.speed, manner.hesitate)
        for (a in act) steps += RoamStep(a.x, a.y, if (a.speed == 1f) manner.speed else a.speed, manner.hesitate, a.dwell, a.pose, a.poke)
        plan = steps
        step = 0
        dwell = 0f
        recent.addLast(top.verb to top.target)
        while (recent.size > 12) recent.removeFirst()
        if (top.verb == "leave") sinceArrived = 0 else sinceArrived++
        val words = when (top.verb) {
            "investigate" -> "investigating"
            "rest" -> "resting"
            "wander" -> "wandering"
            "leave" -> "leaving"
            "greet" -> "coming to say hi to"
            "circle" -> "circling"
            "peek" -> "peeking"
            "spin" -> "spinning"
            else -> "stretching"
        }
        thought = "$words ${top.target}" + if (top.verb == "spin" || top.verb == "stretch") "" else " · ${manner.label}" + if (path == "straight") "" else ", $path"
        val key = "${top.verb}|${top.target}|${manner.id}|$path"
        combos[key] = (combos[key] ?: 0) + 1
        justLooked = 0f
    }

    /** Moves it on by [dt] seconds. */
    fun update(dt: Float, world: RoamWorld) {
        t += dt
        seenH = world.h
        // The owner's company fades over about five minutes of nothing.
        company = clampF(company - dt / 300f, 0f, 1f)
        // Out of sight while the owner is busy with the phone: it may come back early.
        if (away && company > 0.65f && rnd() < dt * 0.12f * company) { step++; dwell = 0f }
        if (plan == null || step >= (plan?.size ?: 0)) choose(world)
        val st = plan?.getOrNull(step)
        var moving = true
        var stepPose = RoamPose.Move
        if (st != null) {
            if (st.x == null) { st.x = x; st.y = y }
            stepPose = st.pose
            val dx = st.x!! - x
            val dy = st.y!! - y
            val d = hypot(dx, dy)
            if (d < 9f) {
                moving = false
                dwell += dt
                if (st.poke != null && dwell < dt * 1.5f) {
                    pokeAt = st.poke
                    pokeT = 1f
                    curious = max(0f, curious - 0.35f)
                }
                if (dwell >= st.dwell) { step++; dwell = 0f }
            }
            if (pause > 0f) { pause -= dt; moving = false }
            else if (moving && rnd() < st.hesitate * dt) pause = 0.3f + rnd() * 0.7f
            val maxSpeed = 78f * st.speed * (0.55f + 0.45f * energy) * temper.pace
            var dvx = 0f
            var dvy = 0f
            if (moving && d > 0.5f) {
                val sp = min(maxSpeed, d * 2.2f)
                dvx = dx / d * sp
                dvy = dy / d * sp
                val wob = wobble(t * 0.9f, 3.1f) * 0.45f * sp
                dvx += -dy / d * wob
                dvy += dx / d * wob
            }
            val k = clampF(dt * 3.2f, 0f, 1f)
            vx += (dvx - vx) * k
            vy += (dvy - vy) * k
        } else {
            vx *= 0.9f
            vy *= 0.9f
        }
        x += vx * dt
        y += vy * dt
        speed = hypot(vx, vy)
        if (speed > 6f) {
            var a = atan2(vy, vx) - hd
            while (a > PIF) a -= TAU
            while (a < -PIF) a += TAU
            hd += a * clampF(dt * 6f, 0f, 1f)
        }
        val last = hist.lastOrNull()
        if (last == null || hypot(x - last.x, y - last.y) > 1.5f) {
            hist.addLast(RoamPt(x, y))
            while (hist.size > 140) hist.removeFirst()
        }
        pose = if (stepPose == RoamPose.Hidden) RoamPose.Hidden else if (moving) RoamPose.Move else stepPose
        sleepy = lerpF(sleepy, if (stepPose == RoamPose.Sleep && !moving) 1f else 0f, clampF(dt * 1.2f, 0f, 1f))
        energy = clampF(energy - dt * 0.007f * (speed / 70f) + (if (stepPose == RoamPose.Sleep && !moving) dt * 0.06f else 0f), 0f, 1f)
        curious = clampF(curious + dt * 0.012f, 0f, 1f)
        play = clampF(play + dt * 0.008f, 0f, 1f)
        alert = max(0f, alert - dt * 0.6f)
        lookT = max(0f, lookT - dt)
        if (lookT <= 0f) look = null
        pokeT = max(0f, pokeT - dt * 1.4f)
        if (pokeT <= 0f) pokeAt = null
        val phase = (t * 0.31f + blinkSeed) % 1f
        blink = if (phase < 0.035f) 0.1f else 1f
    }

    /** Heading in degrees with 0 pointing right, for bodies drawn by the older code. */
    val headingDegrees: Float get() = hd * 180f / PIF

    /** True if it's mostly going up or down the screen rather than across. */
    val goingUpDown: Boolean get() = abs(vy) > abs(vx) * 1.3f
}

/**
 * The dog, cat or fox (drawn by DogDrawing.kt through VisitBody.kt) follows the engine too. This turns
 * where the engine has it into one of the older visit poses: walking or running side-on, seen from above
 * when it's going up or down the screen, sniffing, looking around, bowing for a stretch, napping.
 */
class ClassicBridge {
    private var facingRight = true

    /** Its pose in fractions of a [world] of [ROAM_WIDTH] × world.h, or null while it's out of sight. */
    fun pose(s: Roamer, world: RoamWorld, size: Float = 0.3f): VisitPose? {
        if (s.away) return null
        if (abs(s.vx) > 8f) facingRight = s.vx > 0f
        val moving = s.speed > 8f
        val run = s.speed > 110f
        val (view, doing) = when {
            moving && s.goingUpDown -> BodyView.Above to (if (run) VisitDoing.Run else VisitDoing.Walk)
            moving -> BodyView.Side to (if (run) VisitDoing.Run else VisitDoing.Walk)
            s.pose == RoamPose.Sleep && s.sleepy > 0.5f -> BodyView.Front to VisitDoing.Nap
            s.pose == RoamPose.Sniff -> BodyView.Side to VisitDoing.Sniff
            s.pose == RoamPose.Watch -> BodyView.Front to VisitDoing.LookAround
            s.pose == RoamPose.Stretch -> BodyView.Front to VisitDoing.Bow
            else -> BodyView.Side to VisitDoing.Stand
        }
        val cycle = 2f
        return VisitPose(
            x = s.x / world.w,
            y = s.y / world.h,
            size = size,
            angle = if (view == BodyView.Above) s.headingDegrees + 90f else 0f,
            view = view,
            doing = doing,
            facingRight = facingRight,
            stepTime = s.t % cycle,
            stepSeconds = cycle,
            progress = (s.t % cycle) / cycle,
        )
    }
}
