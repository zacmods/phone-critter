package com.critter.prototype

import kotlin.math.abs

// Reading the accelerometer: telling a bump from a swing from a walk. Pure Kotlin, so the logic
// tests can feed it made-up movements. MotionSense (BodySenses.kt) feeds it the real sensor.

enum class Moved {
    /** A small bump or being picked up. Only the play area's dog reacts to these. */
    Jostle,

    /** A big, fast movement: being swung around. Wheee! */
    Swing,

    /** Several seconds of steady steps. Said once per walk. */
    Walk,
}

/**
 * Feed it the accelerometer's total (in m/s², gravity included) with the time of each reading;
 * [feed] answers when something worth reacting to happened.
 */
class MotionReader {
    private var smoothed = 9.81f
    private var before = 0f
    private var last = 0f
    private var lastAt = 0L
    private var lastJostle = Long.MIN_VALUE / 2
    private var lastSwing = Long.MIN_VALUE / 2
    private val peaks = ArrayDeque<Long>()
    private var walkSaid = false
    private var lastStep = Long.MIN_VALUE / 2

    fun feed(magnitude: Float, atMillis: Long): Moved? {
        val change = abs(magnitude - smoothed)
        smoothed = smoothed * 0.9f + magnitude * 0.1f

        // A step is a peak in the change: higher than the readings either side of it.
        if (last > STEP_LEVEL && last >= before && last > change && lastAt - (peaks.lastOrNull() ?: Long.MIN_VALUE / 2) >= 250L) {
            peaks.addLast(lastAt)
            lastStep = lastAt
        }
        before = last
        last = change
        lastAt = atMillis
        while (peaks.isNotEmpty() && atMillis - peaks.first() > WALK_WINDOW_MILLIS) peaks.removeFirst()
        // A minute without steps ends the walk, so the next one gets noticed again.
        if (atMillis - lastStep > 60_000L) walkSaid = false

        if (change > SWING_LEVEL && atMillis - lastSwing > 6_000L) {
            lastSwing = atMillis
            lastJostle = atMillis
            return Moved.Swing
        }
        if (!walkSaid && steadySteps()) {
            walkSaid = true
            return Moved.Walk
        }
        if (change > JOSTLE_LEVEL && atMillis - lastJostle > 4_000L && atMillis - lastSwing > 4_000L) {
            lastJostle = atMillis
            return Moved.Jostle
        }
        return null
    }

    /** At least 10 steps in the window, spaced like walking (0.3 to 1 s apart) and fairly even. */
    private fun steadySteps(): Boolean {
        if (peaks.size < 10) return false
        val gaps = peaks.zipWithNext { a, b -> (b - a).toFloat() }
        if (gaps.any { it < 300f || it > 1_000f }) return false
        val mean = gaps.average().toFloat()
        val spread = gaps.map { abs(it - mean) }.average().toFloat()
        return spread < mean * 0.25f
    }

    companion object {
        const val JOSTLE_LEVEL = 2.5f
        const val SWING_LEVEL = 8f
        const val STEP_LEVEL = 1.2f
        const val WALK_WINDOW_MILLIS = 8_000L
    }
}
