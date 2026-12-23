package com.critter.prototype

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Visits: in the main look, between conversations, the critter now and then comes into its space in
// its body (the dog, for now), does something for a few seconds, and goes. Pure Kotlin, so the logic
// tests can check the plans and devcheck/dogs.sh can draw them.
//
// There's no ground in the main look: "down" is wherever the critter wants it. It walks the bottom,
// the walls or the ceiling, runs across seen from straight above, peeks in from an edge, and now and
// then plays with what's on the screen (the clock, the pinned apps).
//
// Positions are fractions of the space it roams in: x 0 is the left edge and 1 the right edge, y 0 the
// top and 1 the bottom. [VisitStep.size] is the side of the body's square drawing as a fraction of the
// space's width (the dog fills about 0.7 of it). Front and side views: (x, y) is where its feet are,
// and [VisitStep.angle] turns the whole body around its feet: 0 upright, 90 standing on the left
// wall, -90 on the right wall, 180 upside down on the ceiling. Seen from above: (x, y) is the middle of
// its body and the angle is its heading, 0 up the screen and 90 to the right.

/** How the body is seen: facing you (sitting, sniffing, napping), side-on (walking), or from straight above. */
enum class BodyView { Front, Side, Above }

enum class VisitDoing {
    Walk, Run,
    Stand,      // side or above: standing still
    Sit,        // front: sitting (also used to slide in and out of a peek)
    Sniff,      // front: nose down; side or above: head down, sniffing along
    Nap,        // front: asleep
    LookAround, // front: glancing left, right and up
    Bat,        // front: one paw up, batting at something beside its head
    Swat,       // side: the near front paw swiping at something in front of its nose
    Bow,        // front: a play bow, chest down
    Spin,       // front: chasing its tail
    Shake,      // front: a full-body shake, like after a bath
    Scratch,    // front: scratching behind an ear with a hind paw
    Crouch,     // side: low and wiggling, about to pounce
    Hop,        // side: a leap along an arc
    Roll,       // front: rolling over and over
    Wag,        // side: standing, tail going hard
    Curl,       // above: curled up asleep
}

/** Each kind of visit. [sleepy] ones are for when it's tired; the rest take turns. */
enum class VisitKind(val sleepy: Boolean = false) {
    Stroll, FarOff, UpClose, Nap(sleepy = true),
    Dash, Zoomies, CurlUp(sleepy = true),
    WallWalk, CeilingWalk, Peek, TailWag,
    PlayBow, Pounce, Scratch, RollOver, NoseToGlass,
    SwatClock, BatClock, PawIcon, PeekOverApps,
}

enum class PokeTarget { Clock, Icon }

/** Something on the screen it's playing with. [push] +1 knocks it right, -1 left. [key] names the app for an icon. */
data class Poke(val target: PokeTarget, val key: String = "", val push: Float = 1f)

/** A box on the screen, in fractions of the space. */
data class Spot(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val cx get() = (left + right) / 2f
    val cy get() = (top + bottom) / 2f
}

data class IconSpot(val key: String, val spot: Spot)

/**
 * What's on the home screen, so visits can play with it. [aspect] is the space's height over its
 * width (about 2 on a phone). [appsTop] is the top of everything at the bottom (the pile, the pinned
 * apps, the ask bar and the buttons).
 */
data class VisitScene(
    val aspect: Float = 2f,
    val clock: Spot? = null,
    val icons: List<IconSpot> = emptyList(),
    val appsTop: Float = 0.76f,
)

/** Where the body ends up after [seconds] of [doing]. Every step glides there from where the last one ended. */
data class VisitStep(
    val x: Float,
    val y: Float,
    val size: Float,
    val angle: Float,
    val view: BodyView,
    val doing: VisitDoing,
    val seconds: Float,
    val facingRight: Boolean,
    val poke: Poke? = null,
)

/**
 * One visit. [front]: drawn in front of the clock and apps (only while playing with them; touches
 * still go through to what's underneath). [hideBelow]: hidden below this height, so it can pop up
 * from behind the apps.
 */
class Visit(
    val kind: VisitKind,
    val start: VisitStep,
    val steps: List<VisitStep>,
    val front: Boolean = false,
    val hideBelow: Float? = null,
) {
    val seconds: Float = steps.sumOf { it.seconds.toDouble() }.toFloat()
}

/** The body at one moment. [stepTime] is seconds into the current step and [progress] 0 to 1 through it. */
data class VisitPose(
    val x: Float,
    val y: Float,
    val size: Float,
    val angle: Float,
    val view: BodyView,
    val doing: VisitDoing,
    val facingRight: Boolean,
    val stepTime: Float = 0f,
    val stepSeconds: Float = 0f,
    val progress: Float = 0f,
    val poke: Poke? = null,
)

/** How long until the next visit: a first one soon after the home screen appears, then every minute or two. */
fun nextVisitDelayMillis(random: Random, first: Boolean): Long =
    if (first) random.nextLong(15_000L, 40_000L) else random.nextLong(60_000L, 150_000L)

/**
 * Deals out the kinds of visit like a shuffled deck: each one once before any comes again, and never
 * the same one twice in a row. Kinds that need something the screen doesn't have (no pinned apps to
 * paw at) are skipped this time round. Sleepy visits are naps. Its favourites (which go with its
 * personality) are in the deck twice, so they come round twice as often, still never back to back.
 */
class VisitDeck(private val random: Random) {
    private val pile = ArrayDeque<VisitKind>()
    private var last: VisitKind? = null
    private var dealtFor: Set<VisitKind> = emptySet()

    fun next(scene: VisitScene, sleepy: Boolean, favourites: Set<VisitKind> = emptySet()): VisitKind {
        // A change of personality starts a fresh deck.
        if (favourites != dealtFor) {
            pile.clear()
            dealtFor = favourites
        }
        if (sleepy) {
            val kind = if (last == VisitKind.Nap) VisitKind.CurlUp else if (last == VisitKind.CurlUp) VisitKind.Nap
            else if (random.nextBoolean()) VisitKind.Nap else VisitKind.CurlUp
            last = kind
            return kind
        }
        repeat(VisitKind.entries.size * 2) {
            if (pile.isEmpty()) {
                val awake = VisitKind.entries.filter { !it.sleepy }
                val fresh = (awake + awake.filter { it in favourites }).shuffled(random).toMutableList()
                if (fresh.first() == last && fresh.size > 1) fresh.add(fresh.removeAt(0))
                // Move apart any favourite that landed next to its own second copy.
                for (i in 1 until fresh.size) {
                    if (fresh[i] != fresh[i - 1]) continue
                    val j = fresh.indices.firstOrNull { k ->
                        fresh[k] != fresh[i] && fresh.getOrNull(k - 1) != fresh[i] && fresh.getOrNull(k + 1) != fresh[i] &&
                            fresh.getOrNull(i - 1) != fresh[k] && fresh.getOrNull(i + 1) != fresh[k]
                    } ?: continue
                    val moved = fresh[i]
                    fresh[i] = fresh[j]
                    fresh[j] = moved
                }
                pile.addAll(fresh)
            }
            val kind = pile.removeFirst()
            if (kind != last && fits(kind, scene)) {
                last = kind
                return kind
            }
        }
        last = VisitKind.Stroll
        return VisitKind.Stroll
    }
}

/** Whether the screen has what [kind] plays with. */
fun fits(kind: VisitKind, scene: VisitScene): Boolean = when (kind) {
    VisitKind.SwatClock, VisitKind.BatClock -> scene.clock != null
    VisitKind.PawIcon -> scene.icons.isNotEmpty()
    else -> true
}

// ---- Body geometry, shared with DogDrawing.kt, in the drawing's units (100 to a side) ----

/** Where the feet are in the body's square drawing, as fractions of its side. */
const val FEET_X = 0.5f
const val FEET_Y = 0.92f

/** Side view, facing left: the near front paw at full swat, from the feet. */
const val SWAT_PAW_X = -42.6f
const val SWAT_PAW_Y = -28.5f

/** Front view, not mirrored: the batting paw at full stretch, from the feet (it reaches to the drawing's left). */
const val BAT_PAW_X = -30f
const val BAT_PAW_Y = -44f

/** One swipe of a paw, in seconds. A swat or bat step lasts a whole number of swipes plus [PAW_REST]. */
const val PAW_SWIPE = 0.5f
const val PAW_REST = 0.45f

private fun Random.between(a: Float, b: Float) = a + nextFloat() * (b - a)

/** Fractions of the width per second. Closer (bigger) bodies cross the screen faster, like real ones. */
private fun walkSpeed(size: Float) = 0.1f + 0.22f * size
private fun runSpeed(size: Float) = 2.6f * walkSpeed(size)
private const val ABOVE_WALK = 0.2f
private const val ABOVE_RUN = 0.62f

/** The heading (0 up, 90 right) of a move [dx] widths across and [dy] widths down. */
private fun headingOf(dx: Float, dy: Float): Float = (atan2(dx.toDouble(), -dy.toDouble()) * 180.0 / PI).toFloat()

/** [target] turned by whole circles so it's the closest to [from]: turning 350° the short way is turning -10°. */
private fun nearestAngle(from: Float, target: Float): Float {
    var a = target
    while (a - from > 180f) a -= 360f
    while (a - from < -180f) a += 360f
    return a
}

/** Builds a visit one step at a time. Distances are in widths: a y difference counts [aspect] times. */
private class Planner(val random: Random, val aspect: Float, start: VisitStep) {
    val start = start
    var at = start
    val steps = ArrayList<VisitStep>()

    fun distanceTo(x: Float, y: Float) = hypot(x - at.x, (y - at.y) * aspect)

    /** Which way it faces when moving by (dx, dy) widths, in its own turned frame. Unchanged if it barely moves sideways. */
    fun facingFor(dx: Float, dy: Float, angle: Float): Boolean {
        val a = angle * PI.toFloat() / 180f
        val along = dx * cos(a) + dy * sin(a)
        return if (abs(along) < 1e-4f) at.facingRight else along > 0f
    }

    /**
     * Moves to (x, y). Walking or running side-on it faces the way it goes. Seen from above it first turns
     * to face the way it goes (a quick turn on the spot if it's a big one), then heads there.
     */
    fun moveTo(
        x: Float,
        y: Float,
        speed: Float,
        doing: VisitDoing = VisitDoing.Walk,
        view: BodyView = at.view,
        size: Float = at.size,
        minSeconds: Float = 0.3f,
    ) {
        val dx = x - at.x
        val dy = (y - at.y) * aspect
        val seconds = max(minSeconds, hypot(dx, dy) / speed)
        if (view == BodyView.Above) {
            val heading = if (hypot(dx, dy) < 1e-4f) at.angle else nearestAngle(at.angle, headingOf(dx, dy))
            if (abs(heading - at.angle) > 35f) {
                at = at.copy(angle = heading, view = view, doing = VisitDoing.Walk, seconds = 0.18f + abs(heading - at.angle) / 900f)
                steps += at
            }
            at = VisitStep(x, y, size, heading, view, doing, seconds, at.facingRight)
        } else {
            val facing = if (doing == VisitDoing.Walk || doing == VisitDoing.Run || doing == VisitDoing.Hop) facingFor(dx, dy, at.angle) else at.facingRight
            at = VisitStep(x, y, size, at.angle, view, doing, seconds, facing)
        }
        steps += at
    }

    /** Glides to (x, y) without walking: sliding into or out of a peek, or backing out. */
    fun slideTo(x: Float, y: Float, seconds: Float, doing: VisitDoing = at.doing, view: BodyView = at.view) {
        at = at.copy(x = x, y = y, seconds = seconds, doing = doing, view = view, poke = null)
        steps += at
    }

    fun stay(
        doing: VisitDoing,
        seconds: Float,
        view: BodyView = at.view,
        angle: Float = at.angle,
        facingRight: Boolean = at.facingRight,
        poke: Poke? = null,
    ) {
        at = at.copy(seconds = seconds, doing = doing, view = view, angle = angle, facingRight = facingRight, poke = poke)
        steps += at
    }

    /** [swipes] swats or bats at [poke], then a moment for the paw to come back. */
    fun swipe(doing: VisitDoing, swipes: Int, poke: Poke?, view: BodyView = at.view) =
        stay(doing, swipes * PAW_SWIPE + PAW_REST, view = view, poke = poke)

    fun build(kind: VisitKind, front: Boolean = false, hideBelow: Float? = null) = Visit(kind, start, steps, front, hideBelow)
}

/**
 * Something to walk on: a floor, the ceiling or a wall. [at] gives where its feet are a distance along
 * it (x for a floor or the ceiling, y for a wall). [lo] to [hi] is the open middle; [offLo] and [offHi]
 * are just off each end.
 */
private class Surface(
    val angle: Float,
    val lo: Float,
    val hi: Float,
    val offLo: Float,
    val offHi: Float,
    val at: (Float) -> Pair<Float, Float>,
) {
    val wall get() = angle == 90f || angle == -90f
}

/** Side view: just past the left or right edge, so it walks in from off screen. */
private fun offSide(size: Float, left: Boolean) = if (left) -size * 0.55f else 1f + size * 0.55f

private fun Random.pick(vararg doings: VisitDoing) = doings[nextInt(doings.size)]

/** Plans one visit of [kind] on a screen like [scene]. */
fun planVisit(random: Random, kind: VisitKind, scene: VisitScene = VisitScene()): Visit {
    val r = random
    val aspect = scene.aspect.coerceIn(1.2f, 3f)
    val apps = scene.appsTop.coerceIn(0.55f, 0.95f)
    val fromLeft = r.nextBoolean()
    fun side(x: Float, y: Float, size: Float, facingRight: Boolean, angle: Float = 0f) =
        VisitStep(x, y, size, angle, BodyView.Side, VisitDoing.Walk, 0f, facingRight)
    fun front(x: Float, y: Float, size: Float, angle: Float, facingRight: Boolean = false) =
        VisitStep(x, y, size, angle, BodyView.Front, VisitDoing.Sit, 0f, facingRight)
    // A good height for its feet in the open middle, above the apps.
    fun middleFeet(size: Float) = r.between(0.42f, apps - 0.04f).coerceAtLeast(0.3f + size * 0.7f / aspect)

    // Somewhere to walk for the visits that come in and do a trick: usually a floor across the middle
    // (at a different height each time), but often the ceiling or a wall. A bit smaller off the floor.
    fun surface(floorSize: Float): Pair<Surface, Float> {
        val roll = r.nextFloat()
        val size = if (roll < 0.45f) floorSize else floorSize * 0.8f
        val offY = size * 0.55f / aspect
        val surface = when {
            roll < 0.45f -> {
                val y = middleFeet(size)
                Surface(0f, 0.3f, 0.7f, offSide(size, true), offSide(size, false)) { it to y }
            }
            roll < 0.62f -> Surface(180f, 0.5f, 0.78f, offSide(size, true), offSide(size, false)) { it to 0.004f }
            roll < 0.81f -> Surface(90f, 0.3f, apps - 0.12f, -offY, 1f + offY) { 0.004f to it }
            else -> Surface(-90f, 0.3f, apps - 0.12f, -offY, 1f + offY) { 0.996f to it }
        }
        return surface to size
    }
    // Starts just off one end of [surface], facing along it.
    fun walkOn(surface: Surface, size: Float, fromLo: Boolean): Planner {
        val (x, y) = surface.at(if (fromLo) surface.offLo else surface.offHi)
        val p = Planner(r, aspect, side(x, y, size, true, surface.angle))
        val (tx, ty) = surface.at((surface.lo + surface.hi) / 2f)
        p.at = p.at.copy(facingRight = p.facingFor(tx - x, (ty - y) * aspect, surface.angle))
        return p
    }
    // Walls are long, so it trots a little quicker along them.
    fun speedOn(surface: Surface, size: Float) = walkSpeed(size) * (if (surface.wall) 1.5f else 1f)
    fun Planner.walkAlong(surface: Surface, s: Float, speed: Float) {
        val (x, y) = surface.at(s)
        moveTo(x, y, speed, view = BodyView.Side)
    }
    fun Planner.walkOff(surface: Surface, atLo: Boolean, speed: Float) = walkAlong(surface, if (atLo) surface.offLo else surface.offHi, speed)
    /** Somewhere along the middle of [surface]. */
    fun spotOn(surface: Surface) = r.between(surface.lo, surface.hi)

    when (kind) {
        VisitKind.Stroll -> {
            // Along a floor, a wall or the ceiling, stopping halfway to sniff, sit or look around.
            val (sf, size) = surface(r.between(0.3f, 0.46f))
            val fromLo = r.nextBoolean()
            val p = walkOn(sf, size, fromLo)
            p.walkAlong(sf, spotOn(sf), speedOn(sf, size))
            p.stay(r.pick(VisitDoing.Sniff, VisitDoing.Sit, VisitDoing.LookAround), r.between(2.5f, 4.5f), view = BodyView.Front)
            p.walkOff(sf, if (r.nextFloat() < 0.7f) !fromLo else fromLo, speedOn(sf, size))
            return p.build(kind)
        }
        VisitKind.FarOff -> {
            // Far away: small, pottering about.
            val size = r.between(0.14f, 0.2f)
            val p = Planner(r, aspect, side(offSide(size, fromLeft), r.between(0.3f, apps - 0.15f), size, fromLeft))
            p.moveTo(if (fromLeft) r.between(0.2f, 0.45f) else r.between(0.55f, 0.8f), p.at.y, walkSpeed(size))
            p.stay(VisitDoing.Sit, r.between(2f, 3.5f), view = BodyView.Front)
            p.moveTo(if (fromLeft) r.between(0.55f, 0.8f) else r.between(0.2f, 0.45f), p.at.y, walkSpeed(size), view = BodyView.Side)
            p.stay(VisitDoing.Sniff, r.between(2f, 3f), view = BodyView.Front)
            p.moveTo(offSide(size, !fromLeft), p.at.y, walkSpeed(size), view = BodyView.Side)
            return p.build(kind)
        }
        VisitKind.UpClose -> {
            // Up close: big, half in from one side, sitting a moment, then back out the way it came.
            val size = r.between(0.85f, 1.1f)
            val p = Planner(r, aspect, side(offSide(size, fromLeft), r.between(0.76f, 0.84f), size, fromLeft))
            p.moveTo(if (fromLeft) r.between(0.12f, 0.25f) else r.between(0.75f, 0.88f), p.at.y, walkSpeed(size))
            p.stay(if (r.nextBoolean()) VisitDoing.Sit else VisitDoing.LookAround, r.between(3f, 5f), view = BodyView.Front)
            p.moveTo(offSide(size, fromLeft), p.at.y, walkSpeed(size), view = BodyView.Side)
            return p.build(kind)
        }
        VisitKind.Nap -> {
            // Wanders in, sits, naps, then wanders off. Wherever it likes: the ceiling will do.
            val (sf, size) = surface(r.between(0.3f, 0.42f))
            val fromLo = r.nextBoolean()
            val p = walkOn(sf, size, fromLo)
            p.walkAlong(sf, spotOn(sf), speedOn(sf, size) * 0.8f)
            p.stay(VisitDoing.Sit, r.between(1.2f, 2f), view = BodyView.Front)
            p.stay(VisitDoing.Nap, r.between(5f, 8f))
            p.walkOff(sf, !fromLo, speedOn(sf, size) * 0.8f)
            return p.build(kind)
        }
        VisitKind.Dash -> {
            // Seen from straight above, it runs corner to corner, sometimes stopping halfway for a sniff.
            val size = r.between(0.3f, 0.4f)
            val corner = r.nextInt(4)
            val cx = if (corner % 2 == 0) 0f else 1f
            val cy = if (corner < 2) 0f else 1f
            val m = size * 0.45f
            val sx = if (cx == 0f) -m else 1f + m
            val sy = if (cy == 0f) -m / aspect else 1f + m / aspect
            val ex = 1f - cx + (if (cx == 0f) m else -m)
            val ey = 1f - cy + (if (cy == 0f) m / aspect else -m / aspect)
            val heading = headingOf(ex - sx, (ey - sy) * aspect)
            val p = Planner(r, aspect, VisitStep(sx, sy, size, heading, BodyView.Above, VisitDoing.Run, 0f, true))
            if (r.nextFloat() < 0.45f) {
                val f = r.between(0.4f, 0.6f)
                p.moveTo(sx + (ex - sx) * f, sy + (ey - sy) * f, ABOVE_RUN, VisitDoing.Run)
                p.stay(VisitDoing.Sniff, r.between(1.2f, 2f))
                if (r.nextBoolean()) {
                    p.moveTo(ex, ey, ABOVE_RUN, VisitDoing.Run)
                } else {
                    // Off it goes another way: out a side edge.
                    val right = r.nextBoolean()
                    p.moveTo(if (right) 1f + m else -m, r.between(0.2f, apps), ABOVE_RUN, VisitDoing.Run)
                }
            } else {
                p.moveTo(ex, ey, ABOVE_RUN, VisitDoing.Run)
            }
            return p.build(kind)
        }
        VisitKind.Zoomies -> {
            // Seen from above: tears in, races round a loop or two, and tears off again.
            val size = r.between(0.26f, 0.34f)
            val m = size * 0.45f
            val ccx = r.between(0.42f, 0.58f)
            val ccy = r.between(0.36f, apps - 0.22f)
            val radius = r.between(0.22f, 0.3f)
            val clockwise = r.nextBoolean()
            val dir = if (clockwise) 1f else -1f
            fun loop(a: Float) = Pair(ccx + radius * cos(a), ccy + radius * sin(a) / aspect)
            val a0 = r.between(0f, 2f * PI.toFloat())
            val (lx, ly) = loop(a0)
            // In from the nearer side edge, level with where it joins the loop.
            val fromLeftSide = lx < 0.5f
            val startX = if (fromLeftSide) -m else 1f + m
            val p = Planner(r, aspect, VisitStep(startX, ly, size, if (fromLeftSide) 90f else -90f, BodyView.Above, VisitDoing.Run, 0f, true))
            p.moveTo(lx, ly, ABOVE_RUN, VisitDoing.Run)
            val turns = r.between(1.2f, 1.8f)
            val segments = (turns * 22).roundToInt()
            for (i in 1..segments) {
                val (x, y) = loop(a0 + dir * i * turns * 2f * PI.toFloat() / segments)
                p.moveTo(x, y, ABOVE_RUN, VisitDoing.Run)
            }
            // Off along the way it's going.
            val aEnd = a0 + dir * turns * 2f * PI.toFloat()
            val tx = -sin(aEnd) * dir
            val ty = cos(aEnd) * dir / aspect
            var x = p.at.x
            var y = p.at.y
            var guard = 0
            while (x in -m..1f + m && y in -m / aspect..1f + m / aspect && guard++ < 400) {
                x += tx * 0.02f
                y += ty * 0.02f
            }
            p.moveTo(x, y, ABOVE_RUN, VisitDoing.Run)
            return p.build(kind)
        }
        VisitKind.CurlUp -> {
            // Seen from above: trots in, turns round twice, curls up asleep, then gets up and goes.
            val size = r.between(0.3f, 0.38f)
            val m = size * 0.45f
            val (sx, sy) = edgePoint(r, m, aspect, apps, allowBottom = false)
            val p = Planner(r, aspect, VisitStep(sx, sy, size, 0f, BodyView.Above, VisitDoing.Walk, 0f, true))
            val tx = r.between(0.3f, 0.7f)
            val ty = r.between(0.32f, apps - 0.15f)
            p.at = p.at.copy(angle = headingOf(tx - sx, (ty - sy) * aspect))
            p.moveTo(tx, ty, ABOVE_WALK)
            val spin = if (r.nextBoolean()) 720f else -720f
            p.at = p.at.copy(angle = p.at.angle + spin, doing = VisitDoing.Walk, seconds = 1.8f)
            p.steps += p.at
            p.stay(VisitDoing.Curl, r.between(6f, 9f))
            p.stay(VisitDoing.Stand, 0.6f)
            val (ex, ey) = edgePoint(r, m, aspect, apps, allowBottom = false)
            p.moveTo(ex, ey, ABOVE_WALK)
            return p.build(kind)
        }
        VisitKind.WallWalk -> {
            // Walks down (or up) the left or right side of the screen, as if that were the floor.
            val size = r.between(0.26f, 0.36f)
            val leftWall = r.nextBoolean()
            val angle = if (leftWall) 90f else -90f
            val x = if (leftWall) 0.004f else 0.996f
            val offY = size * 0.55f / aspect
            val fromTop = r.nextFloat() < 0.65f
            val p = Planner(r, aspect, side(x, if (fromTop) -offY else 1f + offY, size, true, angle))
            p.at = p.at.copy(facingRight = p.facingFor(0f, if (fromTop) 1f else -1f, angle))
            p.moveTo(x, r.between(0.32f, apps - 0.12f), walkSpeed(size) * 1.5f)
            when (r.nextInt(3)) {
                0 -> p.stay(VisitDoing.Sniff, r.between(1.5f, 2.5f))
                1 -> p.stay(VisitDoing.Sit, r.between(2f, 3f), view = BodyView.Front)
                else -> p.stay(VisitDoing.LookAround, r.between(2f, 3f), view = BodyView.Front)
            }
            p.moveTo(x, if (fromTop) 1f + offY else -offY, walkSpeed(size) * 1.5f, view = BodyView.Side)
            return p.build(kind)
        }
        VisitKind.CeilingWalk -> {
            // Upside down along the top of the screen.
            val size = r.between(0.24f, 0.32f)
            val y = 0.004f
            val p = Planner(r, aspect, side(offSide(size, fromLeft), y, size, true, 180f))
            p.at = p.at.copy(facingRight = p.facingFor(if (fromLeft) 1f else -1f, 0f, 180f))
            p.moveTo(r.between(0.45f, 0.7f), y, walkSpeed(size))
            p.stay(r.pick(VisitDoing.LookAround, VisitDoing.Sniff), r.between(1.8f, 3f), view = BodyView.Front)
            p.moveTo(offSide(size, !fromLeft), y, walkSpeed(size), view = BodyView.Side)
            return p.build(kind)
        }
        VisitKind.Peek -> {
            // Only its head, peeking in from the top or a side, glancing about, then gone.
            val size = r.between(0.45f, 0.65f)
            val edge = r.nextInt(3) // 0 top, 1 left, 2 right
            val hidden = size * 0.8f
            val shown = size * 0.3f
            val at = r.between(0.25f, 0.6f)
            val (angle, hx, hy) = when (edge) {
                0 -> Triple(180f, r.between(0.3f, 0.75f), -hidden / aspect)
                1 -> Triple(90f, -hidden, at)
                else -> Triple(-90f, 1f + hidden, at)
            }
            val p = Planner(r, aspect, front(hx, hy, size, angle))
            val (sx, sy) = when (edge) {
                0 -> hx to -shown / aspect
                1 -> -shown to at
                else -> (1f + shown) to at
            }
            p.slideTo(sx, sy, 0.45f, VisitDoing.Sit)
            p.stay(VisitDoing.LookAround, r.between(2.4f, 3.6f))
            if (r.nextBoolean()) p.stay(VisitDoing.Sniff, r.between(0.8f, 1.4f))
            p.slideTo(hx, hy, 0.35f, VisitDoing.Sit)
            return p.build(kind)
        }
        VisitKind.TailWag -> {
            // Just its back end, in from a side, tail going.
            val size = r.between(0.4f, 0.55f)
            val y = r.between(0.35f, apps - 0.08f)
            // Facing out, so its head stays off screen and its tail is in.
            val hiddenX = if (fromLeft) -size * 0.4f else 1f + size * 0.4f
            val shownX = if (fromLeft) size * 0.04f else 1f - size * 0.04f
            val p = Planner(r, aspect, side(hiddenX, y, size, !fromLeft).copy(doing = VisitDoing.Wag))
            p.slideTo(shownX, y, 0.6f, VisitDoing.Wag)
            p.stay(VisitDoing.Wag, r.between(2f, 3.2f))
            p.slideTo(hiddenX, y, 0.6f, VisitDoing.Wag)
            return p.build(kind)
        }
        VisitKind.PlayBow -> {
            // A play bow, a few turns chasing its tail, a shake, and off.
            val (sf, size) = surface(r.between(0.3f, 0.42f))
            val fromLo = r.nextBoolean()
            val p = walkOn(sf, size, fromLo)
            p.walkAlong(sf, spotOn(sf), speedOn(sf, size))
            p.stay(VisitDoing.Bow, r.between(1.2f, 1.6f), view = BodyView.Front)
            p.stay(VisitDoing.Spin, if (r.nextBoolean()) 1.6f else 2.4f)
            p.stay(VisitDoing.Shake, 0.8f)
            p.stay(VisitDoing.Sit, 0.6f)
            p.walkOff(sf, r.nextBoolean(), speedOn(sf, size) * 1.3f)
            return p.build(kind)
        }
        VisitKind.Pounce -> {
            // Spots something, crouches, wiggles, pounces on it, and sniffs where it landed.
            val (sf, size) = surface(r.between(0.3f, 0.4f))
            val fromLo = r.nextBoolean()
            val p = walkOn(sf, size, fromLo)
            val leap = r.between(0.22f, 0.32f) / (if (sf.wall) aspect else 1f)
            val third = (sf.hi - sf.lo) / 3f
            val crouchAt = if (fromLo) r.between(sf.lo - 0.1f, sf.lo + third) else r.between(sf.hi - third, sf.hi + 0.1f)
            p.walkAlong(sf, crouchAt, speedOn(sf, size))
            p.stay(VisitDoing.Crouch, r.between(1.1f, 1.7f))
            val (lx, ly) = sf.at(crouchAt + if (fromLo) leap else -leap)
            p.moveTo(lx, ly, 1f, VisitDoing.Hop, minSeconds = 0.55f)
            p.stay(VisitDoing.Sniff, r.between(1.4f, 2f), view = BodyView.Front)
            p.walkOff(sf, !fromLo, speedOn(sf, size))
            return p.build(kind)
        }
        VisitKind.Scratch -> {
            // Sits down for a good scratch behind the ear, shakes, looks about, and goes.
            val (sf, size) = surface(r.between(0.32f, 0.44f))
            val fromLo = r.nextBoolean()
            val p = walkOn(sf, size, fromLo)
            p.walkAlong(sf, spotOn(sf), speedOn(sf, size))
            p.stay(VisitDoing.Sit, 0.5f, view = BodyView.Front)
            p.stay(VisitDoing.Scratch, r.between(1.4f, 2.2f))
            p.stay(VisitDoing.Shake, 0.8f)
            p.stay(VisitDoing.LookAround, r.between(1.2f, 2f))
            p.walkOff(sf, !fromLo, speedOn(sf, size))
            return p.build(kind)
        }
        VisitKind.RollOver -> {
            // Rolls over and over along whatever it's standing on, shakes it off, and goes.
            val (sf, size) = surface(r.between(0.3f, 0.38f))
            val fromLo = r.nextBoolean()
            val p = walkOn(sf, size, fromLo)
            // One full roll covers about its own width and a half.
            val rolls = if (r.nextBoolean()) 1 else 2
            val travel = rolls * size * 0.55f / (if (sf.wall) aspect else 1f)
            val third = (sf.hi - sf.lo) / 3f
            val startAt = if (fromLo) r.between(sf.lo - 0.1f, sf.lo + third * 0.5f) else r.between(sf.hi - third * 0.5f, sf.hi + 0.1f)
            p.walkAlong(sf, startAt, speedOn(sf, size))
            p.stay(VisitDoing.Bow, 0.7f, view = BodyView.Front)
            val (rx, ry) = sf.at(startAt + if (fromLo) travel else -travel)
            val rollsRight = p.facingFor(rx - p.at.x, (ry - p.at.y) * aspect, sf.angle)
            p.at = p.at.copy(x = rx, y = ry, doing = VisitDoing.Roll, seconds = 0.85f * rolls, facingRight = rollsRight)
            p.steps += p.at
            p.stay(VisitDoing.Shake, 0.8f)
            p.stay(VisitDoing.Sit, r.between(0.8f, 1.4f))
            p.walkOff(sf, !fromLo, speedOn(sf, size))
            return p.build(kind)
        }
        VisitKind.NoseToGlass -> {
            // Right up close: a big head rises from behind the apps, sniffs the glass, and sinks away.
            val size = r.between(1.25f, 1.5f)
            val x = r.between(0.3f, 0.7f)
            val hiddenY = apps + size * 0.74f / aspect
            val shownY = apps - 0.08f + size * 0.5f / aspect
            val p = Planner(r, aspect, front(x, hiddenY, size, 0f))
            p.slideTo(x, shownY, 0.9f, VisitDoing.Sit)
            p.stay(VisitDoing.Sniff, r.between(1.8f, 2.6f))
            p.stay(VisitDoing.LookAround, r.between(1.2f, 2f))
            if (r.nextBoolean()) p.stay(VisitDoing.Sniff, r.between(0.8f, 1.4f))
            p.slideTo(x, hiddenY, 0.8f, VisitDoing.Sit)
            return p.build(kind, hideBelow = apps)
        }
        VisitKind.SwatClock -> {
            // Reaches in from the left edge and swats at the clock.
            val clock = scene.clock ?: return planVisit(r, VisitKind.Stroll, scene)
            // Big, so its head and paw come in from the edge with the rest of it out of sight. It swats
            // low on the digits, which leaves room for its head under the top of the screen.
            val size = r.between(0.5f, 0.58f)
            val u = size / 100f
            val pawX = clock.left + 0.09f
            val pawY = clock.top + (clock.bottom - clock.top) * 0.78f
            // Facing right, the paw is in front of its nose: to the right of and above its feet.
            val feetX = pawX + SWAT_PAW_X * u
            val feetY = pawY - SWAT_PAW_Y * u / aspect
            val p = Planner(r, aspect, side(feetX - size * 0.45f, feetY, size, true).copy(doing = VisitDoing.Stand))
            p.moveTo(feetX, feetY, walkSpeed(size), minSeconds = 0.7f)
            p.stay(VisitDoing.Stand, r.between(0.3f, 0.6f))
            val poke = Poke(PokeTarget.Clock, push = 1f)
            p.swipe(VisitDoing.Swat, r.nextInt(3, 6), poke)
            p.stay(if (r.nextBoolean()) VisitDoing.Wag else VisitDoing.Stand, r.between(0.6f, 1.1f))
            if (r.nextBoolean()) p.swipe(VisitDoing.Swat, 2, poke)
            p.slideTo(feetX - size * 0.45f, feetY, 0.55f, VisitDoing.Stand)
            return p.build(kind, front = true)
        }
        VisitKind.BatClock -> {
            // Hangs upside down from the top and bats at the clock beside its head.
            val clock = scene.clock ?: return planVisit(r, VisitKind.Stroll, scene)
            val pawX = clock.right - 0.03f
            val pawY = clock.cy
            // Big enough that, hanging from the top, its paw reaches the clock; often its feet are out of sight.
            val size = r.between(0.4f, 0.5f).coerceAtLeast(pawY * aspect / -BAT_PAW_Y * 100f).coerceAtMost(0.6f)
            val u = size / 100f
            // Upside down and mirrored, the batting paw reaches to the screen's left and down.
            val feetX = pawX - BAT_PAW_X * u
            val feetY = pawY + BAT_PAW_Y * u / aspect
            val hiddenY = feetY - size * 0.75f / aspect
            val p = Planner(r, aspect, front(feetX, hiddenY, size, 180f, facingRight = true))
            p.slideTo(feetX, feetY, 0.7f, VisitDoing.Sit)
            p.stay(VisitDoing.LookAround, r.between(0.6f, 1f))
            val poke = Poke(PokeTarget.Clock, push = -1f)
            p.swipe(VisitDoing.Bat, r.nextInt(3, 6), poke)
            p.stay(VisitDoing.Sit, r.between(0.5f, 0.9f))
            if (r.nextBoolean()) p.swipe(VisitDoing.Bat, 2, poke)
            p.slideTo(feetX, hiddenY, 0.5f, VisitDoing.Sit)
            return p.build(kind, front = true)
        }
        VisitKind.PawIcon -> {
            // Walks along the pinned apps to one of them and paws at it.
            if (scene.icons.isEmpty()) return planVisit(r, VisitKind.Stroll, scene)
            val icon = scene.icons[r.nextInt(scene.icons.size)]
            val spot = icon.spot
            // Sized so its paw meets the icon a little above the middle.
            val pawY = spot.top + (spot.bottom - spot.top) * 0.35f
            val size = ((spot.bottom - pawY) * aspect / -SWAT_PAW_Y * 100f).coerceIn(0.2f, 0.38f)
            val u = size / 100f
            val left = spot.cx < 0.5f
            val feetX = if (left) spot.left + 0.012f + SWAT_PAW_X * u else spot.right - 0.012f - SWAT_PAW_X * u
            val feetY = spot.bottom
            val p = Planner(r, aspect, side(offSide(size, left), feetY, size, left))
            p.moveTo(feetX, feetY, walkSpeed(size))
            p.stay(VisitDoing.Sniff, r.between(0.6f, 1f))
            val poke = Poke(PokeTarget.Icon, icon.key, push = if (left) 1f else -1f)
            p.swipe(VisitDoing.Swat, r.nextInt(3, 5), poke)
            p.stay(VisitDoing.Stand, r.between(0.4f, 0.8f))
            if (r.nextBoolean()) p.swipe(VisitDoing.Swat, 2, poke)
            p.moveTo(offSide(size, if (r.nextBoolean()) left else !left), feetY, walkSpeed(size))
            return p.build(kind, front = true)
        }
        VisitKind.PeekOverApps -> {
            // Pops up from behind the apps, ducks down, pops up somewhere else.
            val size = r.between(0.36f, 0.48f)
            val hiddenY = apps + size * 0.75f / aspect
            val shownY = apps + size * 0.3f / aspect
            var x = r.between(0.15f, 0.85f)
            val p = Planner(r, aspect, front(x, hiddenY, size, 0f))
            val pops = r.nextInt(2, 4)
            for (i in 0 until pops) {
                p.slideTo(x, shownY, 0.35f, VisitDoing.Sit)
                p.stay(VisitDoing.LookAround, r.between(1.2f, 2f))
                p.slideTo(x, hiddenY, 0.3f, VisitDoing.Sit)
                if (i < pops - 1) {
                    var next = r.between(0.15f, 0.85f)
                    if (abs(next - x) < 0.3f) next = if (x < 0.5f) x + 0.35f else x - 0.35f
                    x = next.coerceIn(0.12f, 0.88f)
                    p.slideTo(x, hiddenY, r.between(0.4f, 0.8f), VisitDoing.Sit)
                }
            }
            return p.build(kind, hideBelow = apps)
        }
    }
}

/** A point just off the top, left or right edge (or the bottom, if [allowBottom]), [m] widths out. */
private fun edgePoint(r: Random, m: Float, aspect: Float, apps: Float, allowBottom: Boolean): Pair<Float, Float> =
    when (r.nextInt(if (allowBottom) 4 else 3)) {
        0 -> r.between(0.2f, 0.8f) to -m / aspect
        1 -> -m to r.between(0.25f, apps - 0.1f)
        2 -> (1f + m) to r.between(0.25f, apps - 0.1f)
        else -> r.between(0.2f, 0.8f) to 1f + m / aspect
    }

/** Smooth start and stop, for slides. */
private fun smooth(u: Float): Float = u * u * (3f - 2f * u)

private fun moving(doing: VisitDoing) =
    doing == VisitDoing.Walk || doing == VisitDoing.Run || doing == VisitDoing.Hop || doing == VisitDoing.Roll

/** Where the body is and what it's doing [t] seconds into [visit]. Past the end, it stays where it left. */
fun visitAt(visit: Visit, t: Float): VisitPose {
    var from = visit.start
    var left = t.coerceAtLeast(0f)
    for ((i, step) in visit.steps.withIndex()) {
        if (left <= step.seconds || i == visit.steps.lastIndex) {
            val u = if (step.seconds <= 0f) 1f else (left / step.seconds).coerceIn(0f, 1f)
            val e = if (moving(step.doing)) u else smooth(u)
            fun mix(a: Float, b: Float) = a + (b - a) * e
            return VisitPose(
                x = mix(from.x, step.x),
                y = mix(from.y, step.y),
                size = mix(from.size, step.size),
                angle = mix(from.angle, step.angle),
                view = step.view,
                doing = step.doing,
                facingRight = step.facingRight,
                stepTime = min(left, step.seconds),
                stepSeconds = step.seconds,
                progress = u,
                poke = step.poke,
            )
        }
        left -= step.seconds
        from = step
    }
    return VisitPose(from.x, from.y, from.size, from.angle, from.view, VisitDoing.Sit, from.facingRight)
}

// ---- Timing of the moves, shared by the drawing and the screen's reactions ----

/** How many swipes a swat or bat step of [seconds] holds. */
fun swipesIn(seconds: Float): Int = max(0, ((seconds - PAW_REST) / PAW_SWIPE).roundToInt())

/** How far out the paw is during a swat or bat: 0 at rest, 1 at the hit. Out fast, back slower. */
fun pawSwing(stepTime: Float, stepSeconds: Float): Float {
    val n = swipesIn(stepSeconds)
    if (stepTime < 0f || stepTime >= n * PAW_SWIPE) return 0f
    val s = stepTime - floor(stepTime / PAW_SWIPE) * PAW_SWIPE
    return when {
        s < 0.12f -> smooth(s / 0.12f)
        s < 0.17f -> 1f
        s < 0.42f -> 1f - smooth((s - 0.17f) / 0.25f)
        else -> 0f
    }
}

/** The moment in each swipe the paw lands. */
const val PAW_HIT = 0.12f

/** How the thing being pawed wobbles, about -1 to 1: a jolt at each hit that dies away. */
fun pokeWobble(stepTime: Float, stepSeconds: Float): Float {
    val n = swipesIn(stepSeconds)
    if (n == 0 || stepTime < PAW_HIT) return 0f
    val k = min(n - 1, floor((stepTime - PAW_HIT) / PAW_SWIPE).toInt())
    val since = stepTime - PAW_HIT - k * PAW_SWIPE
    return (exp(-6.5f * since) * sin(24f * since) * 1.45f).coerceIn(-1f, 1f)
}

/** Glancing about: left, right, up and back, about a second each. */
fun lookAroundAt(stepTime: Float): Look {
    val glances = listOf(Look(-0.9f, -0.1f, 0f), Look(0.9f, -0.15f, 0f), Look(0.25f, -0.8f, 0f), Look(0f, 0.2f, 0.1f))
    return glances[(floor(stepTime / 0.95f).toInt()).mod(glances.size)]
}

/** Chasing its tail: the sideways scale through [turns] full turns over the step. Negative is facing the other way. */
fun spinSqueeze(progress: Float, turns: Int): Float {
    val c = cos(progress.coerceIn(0f, 1f) * 2f * PI.toFloat() * turns)
    return if (c < 0f) min(c, -0.06f) else max(c, 0.06f)
}

/** Turns in a spin step of [seconds]: about one every 0.8 s. */
fun spinTurns(seconds: Float): Int = max(1, (seconds / 0.8f).roundToInt())

/** A shake, like after a bath: fast side to side, strongest in the middle. -1 to 1. */
fun shakeAt(stepTime: Float, progress: Float): Float =
    sin(stepTime * 2f * PI.toFloat() * 6.5f) * sin(progress.coerceIn(0f, 1f) * PI.toFloat())

/** How far into a play bow: down quickly, held, up again. */
fun bowAmount(progress: Float): Float = min(1f, min(progress / 0.22f, (1f - progress) / 0.22f)).coerceIn(0f, 1f)

/** How high a leap is at [progress], 0 at take-off and landing, 1 at the top. */
fun hopHeight(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return 4f * p * (1f - p)
}

/** How to place the body's square drawing (as wide as the space) for [pose], in pixels of a [w] × [h] space. */
class Placement(val pivotX: Float, val pivotY: Float, val translationX: Float, val translationY: Float, val scale: Float, val rotation: Float)

fun placeBody(pose: VisitPose, w: Float, h: Float): Placement {
    val above = pose.view == BodyView.Above
    val px = FEET_X
    val py = if (above) 0.5f else FEET_Y
    return Placement(px, py, pose.x * w - px * w, pose.y * h - py * w, pose.size, if (above) 0f else pose.angle)
}
