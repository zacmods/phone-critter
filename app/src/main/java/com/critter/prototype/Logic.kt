package com.critter.prototype

import kotlin.math.sqrt

// Small pieces of plain logic with no Android code, so they can be tested on any computer.

/** How many apps can be pinned to the home screen. */
const val MAX_FAVORITES = 5

/**
 * Pins [key] if it isn't pinned, unpins it if it is.
 * Returns the new list, or null when the row is already full.
 */
fun togglePinned(pinned: List<String>, key: String, max: Int = MAX_FAVORITES): List<String>? =
    when {
        key in pinned -> pinned - key
        pinned.size >= max -> null
        else -> pinned + key
    }

/** Where the critter is after moving [distance] from ([x], [depth]) toward ([targetX], [targetDepth]). */
data class WalkStep(val x: Float, val depth: Float, val arrived: Boolean)

fun stepToward(x: Float, depth: Float, targetX: Float, targetDepth: Float, distance: Float): WalkStep {
    val dx = targetX - x
    val dd = targetDepth - depth
    val remaining = sqrt(dx * dx + dd * dd)
    if (remaining <= distance || remaining == 0f) return WalkStep(targetX, targetDepth, true)
    val part = distance / remaining
    return WalkStep(x + dx * part, depth + dd * part, false)
}

/** How big the critter looks at a given depth: 0 is far away (half size), 1 is up close (full size). */
fun depthScale(depth: Float): Float = 0.5f + 0.5f * depth.coerceIn(0f, 1f)

/** A name to use when the owner doesn't pick one. */
const val DEFAULT_NAME = "Buddy"

/** Tidies a typed name: no stray spaces, not too long, never empty. */
fun cleanCritterName(typed: String): String =
    typed.trim().replace(Regex("""\s+"""), " ").take(20).trim().ifEmpty { DEFAULT_NAME }

/** A timed mode ("let me be", privacy) is on while its end time is still ahead. 0 means off. */
fun isStillOn(until: Long, now: Long): Boolean = until > now

/** Stands for "until I turn it off". */
const val UNTIL_TURNED_OFF = Long.MAX_VALUE

/**
 * The safety net: if the critter has crashed twice within two minutes, start with it
 * switched off, so a home screen that keeps crashing can never lock someone out of their phone.
 */
fun shouldStartSafely(crashCount: Int, lastCrashAt: Long, now: Long): Boolean =
    crashCount >= 2 && now - lastCrashAt in 0L..120_000L
