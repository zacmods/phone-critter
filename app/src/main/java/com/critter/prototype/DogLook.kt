package com.critter.prototype

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Where the critter looks, and the timing of its little moves. No Android code in here, so it can
// be tested on any computer. DogView.kt draws the result.
//
// From the visual direction doc: big eyes on the home screen all day can feel like being watched.
// So at rest its eyes are soft (lids half down) and it glances around. It looks straight at you
// only when you engage, and it looks up at your finger the moment you touch the screen.

/** What the critter is feeling right now. Drives both the drawing and the status line. */
enum class Mood {
    Happy,      // awake, content
    Excited,    // petted, picked up, or greeting you
    Alert,      // something needs your attention: ears up, eyes wide
    Wary,       // something smells off: ears back, eyes narrowed, growling
    Eating,     // charging
    Sleepy,     // low battery or late at night
    Napping,    // left alone for a while, or full and resting on the charger
    Bedtime,    // plugged in at the owner's bedtime: settled in for the night, the den dimmed
    Resting,    // "Let me be": quiet, small, no reactions
    Private,    // privacy mode: paws over its eyes, not looking or listening
}

/** Where it's looking: [x] and [y] from -1 to 1 (left/up to right/down), [lid] from 0 (open) to 1 (closed). */
data class Look(val x: Float, val y: Float, val lid: Float)

/** How long it watches the spot you touched. */
const val LOOK_AT_TOUCH_MILLIS = 2_500L

/** How long after a touch it stays bright-eyed and looking at you. */
const val ENGAGED_MILLIS = 8_000L

/** A direction toward a touch [dx], [dy] pixels away, where [reach] pixels away counts as "fully". At most 1 long. */
fun towardTouch(dx: Float, dy: Float, reach: Float): Look {
    if (reach <= 0f) return Look(0f, 0f, 0f)
    var x = dx / reach
    var y = dy / reach
    val length = sqrt(x * x + y * y)
    if (length > 1f) {
        x /= length
        y /= length
    }
    return Look(x, y, 0f)
}

/**
 * Where it looks right now. [sinceTouch] is milliseconds since the owner last touched the screen
 * (negative or huge if never), [touch] the direction of that touch, [t] its animation clock in seconds.
 * [attentive]: excited, alert or wary, so it looks straight at you. [eating]: it watches its bowl.
 */
fun lookFor(sinceTouch: Long, touch: Look?, t: Float, attentive: Boolean, eating: Boolean): Look = when {
    attentive -> Look(0f, 0f, 0f)
    touch != null && sinceTouch in 0L..LOOK_AT_TOUCH_MILLIS -> touch.copy(lid = 0f)
    sinceTouch in 0L..ENGAGED_MILLIS -> Look(0f, 0f, 0f)
    eating -> Look(0.35f, 0.7f, 0.35f)
    // At rest: soft eyes, lids a little down, gaze drifting slowly and mostly low. Never a fixed stare,
    // and not too far sideways: half-closed eyes looking sideways read as suspicious.
    else -> Look(sin(t * 0.23f) * 0.35f, 0.4f + sin(t * 0.17f) * 0.15f, 0.3f)
}

/** One-off moves that go with the rituals. */
enum class Gesture(val seconds: Float) {
    /** A morning stretch with a yawn. */
    Stretch(2.6f),

    /** Two turns in a circle before lying down for the night. */
    Circle(1.6f),
}

/** How far into the stretch: 0 at the start and end, 1 in the middle, easing in and out. */
fun stretchAmount(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val s = sin(p * PI).toFloat()
    return s * s
}

/** The mouth opens in a yawn in the middle of the stretch. */
fun yawning(progress: Float): Boolean = progress in 0.35f..0.75f

/**
 * The flat, cartoon way of turning: the drawing is squeezed sideways to a sliver and back out.
 * [turn] goes from 0 (front view) to 1 (side view). Returns the sideways scale, never quite 0.
 */
fun turnSqueeze(turn: Float): Float = abs(cos(turn.coerceIn(0f, 1f) * PI).toFloat()).coerceAtLeast(0.06f)

/** Which way it's showing during a turn: front view for the first half, side view for the second. */
fun showsSide(turn: Float): Boolean = turn >= 0.5f

/**
 * Turning in a circle: the sideways scale through two full turns. Negative means it's facing the
 * other way, which flips the drawing.
 */
fun circleSqueeze(progress: Float): Float {
    val c = cos(progress.coerceIn(0f, 1f) * 4 * PI).toFloat()
    return if (c < 0f) minOf(c, -0.06f) else maxOf(c, 0.06f)
}
