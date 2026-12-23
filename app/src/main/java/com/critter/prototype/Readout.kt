package com.critter.prototype

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

// The battery and smoothness readout (0.27.1), on Controls → For testing.
// Pure: no Android code. ReadoutKeeper.kt reads the battery and the frame clock and hands them in.
//
// Battery: a reading every minute while the critter's screen is up, one when it goes, and one when it
// comes back. The time between two readings is "home" (its screen was up) or elsewhere. From 0.27.2,
// elsewhere is split into other apps with the screen on, and the screen off, using the screen signals the
// app gets while notification access is on; without them it stays "elsewhere", not told apart.
// Stretches spent charging, or in deep sleep, aren't counted.
// Smoothness: how far apart the frames come while it's about, and how long each body takes to draw.

/** One look at the battery. [counter] is the charge left in the phone's own units, 0 when the phone doesn't say. */
data class BatteryReading(val atMs: Long, val level: Int, val counter: Long, val plugged: Boolean)

/** What the time between two readings was. Elsewhere: screen on or off not known. */
enum class Stretch { Home, Elsewhere, ScreenOn, ScreenOff, Skip }

/** What the critter was doing, for the time split. */
enum class RoamState { About, Asleep, Away }

/** Less than this on battery and a rate would be mostly noise. */
const val MIN_TALLY_MS = 15 * 60_000L

/** Under 3 hours on the home screen, the rate is rough: the phone counts in whole percents. */
const val SETTLED_TALLY_MS = 3 * 60 * 60_000L

/** A frame slower than this (under 40 a second) counts as slow; slower than [STUTTER_NS] (under 20) as a stutter. */
const val SLOW_FRAME_NS = 25_000_000L
const val STUTTER_NS = 50_000_000L

/** Under this the screen counts as at its lower rate (60 Hz on the A15, whose higher one is 90). */
const val LOW_HZ = 75f

/** Gaps longer than this between frames are a pause (it went to sleep, or the screen went), not a slow frame. */
const val FRAME_GAP_NS = 250_000_000L

/**
 * How much battery went between two readings, in percent; null when it can't be counted (charging at
 * either end, or the battery went up). Uses the finer charge counter when the phone has one and it
 * agrees with the level; otherwise the whole-percent level.
 */
fun drainBetween(a: BatteryReading, b: BatteryReading): Double? {
    if (b.atMs <= a.atMs || a.plugged || b.plugged) return null
    if (a.level !in 1..100 || b.level !in 0..100 || b.level > a.level) return null
    if (a.counter > 0 && b.counter > 0 && b.counter <= a.counter) {
        val full = a.counter * 100.0 / a.level
        val percent = (a.counter - b.counter) * 100.0 / full
        // A counter far from the level is in odd units on this phone: trust the level instead.
        if (abs(percent - (a.level - b.level)) <= 2.0) return percent
    }
    return (a.level - b.level).toDouble()
}

/** Battery used over some time on battery. */
data class DrainTally(val ms: Long = 0L, val percent: Double = 0.0) {
    operator fun plus(o: DrainTally) = DrainTally(ms + o.ms, percent + o.percent)

    /** Percent an hour, once there's [MIN_TALLY_MS] to go on. */
    fun perHour(): Double? = if (ms < MIN_TALLY_MS) null else percent / (ms / 3_600_000.0)
}

/** How one body has been drawing. */
data class FrameTally(
    val frames: Long = 0L,
    val ns: Long = 0L,
    val slow: Long = 0L,
    val stutters: Long = 0L,
    val drawNs: Long = 0L,
    val draws: Long = 0L,
    /** Frames the screen could have shown in the same time, at its rate then (0.27.3). */
    val paceFrames: Double = 0.0,
    /** Time with the screen at its lower rate (under [LOW_HZ]). */
    val lowHzNs: Long = 0L,
) {
    /**
     * One frame, [intervalNs] after the one before, with the screen at [hz] frames a second (0 if not known).
     * A long gap is a pause, and isn't counted.
     */
    fun frame(intervalNs: Long, hz: Float = 0f): FrameTally {
        if (intervalNs <= 0L || intervalNs > FRAME_GAP_NS) return this
        return copy(
            frames = frames + 1,
            ns = ns + intervalNs,
            slow = slow + if (intervalNs > SLOW_FRAME_NS) 1 else 0,
            stutters = stutters + if (intervalNs > STUTTER_NS) 1 else 0,
            paceFrames = paceFrames + if (hz > 0f) intervalNs * hz / 1e9 else 0.0,
            lowHzNs = lowHzNs + if (hz > 0f && hz < LOW_HZ) intervalNs else 0L,
        )
    }

    /** The share of the screen's own pace it kept up, 0 to 1, or null when the screen's rate wasn't known. */
    fun pace(): Double? = if (paceFrames < 1.0) null else minOf(1.0, frames / paceFrames)

    fun drew(spentNs: Long): FrameTally = if (spentNs <= 0L) this else copy(drawNs = drawNs + spentNs, draws = draws + 1)

    fun perSecond(): Double = if (ns <= 0L) 0.0 else frames * 1e9 / ns

    operator fun plus(o: FrameTally) = FrameTally(
        frames + o.frames, ns + o.ns, slow + o.slow, stutters + o.stutters, drawNs + o.drawNs, draws + o.draws,
        paceFrames + o.paceFrames, lowHzNs + o.lowHzNs,
    )
}

data class Readout(
    val sinceMs: Long = 0L,
    val home: DrainTally = DrainTally(),
    val elsewhere: DrainTally = DrainTally(),
    val screenOn: DrainTally = DrainTally(),
    val screenOff: DrainTally = DrainTally(),
    val aboutMs: Long = 0L,
    val asleepMs: Long = 0L,
    val awayMs: Long = 0L,
    val bodies: Map<String, FrameTally> = emptyMap(),
    val last: BatteryReading? = null,
    val lastStretch: Stretch = Stretch.Elsewhere,
    /** Time away from the critter's screen with the screen signals heard, and not heard (0.27.3; charging included). */
    val heardMs: Long = 0L,
    val deafMs: Long = 0L,
    /** How often the app, and its notification access, started (0.27.3). Each start after the first means it had been stopped. */
    val appStarts: Int = 0,
    val listenerStarts: Int = 0,
    /** The smoothness tour (0.27.5): every body in turn, its frames kept apart from everyday use. 0: never run. */
    val tourAt: Long = 0L,
    val tour: Map<String, FrameTally> = emptyMap(),
)

/**
 * A new battery reading. The time since the last one counts as [was]; the time from now on will count
 * as [next] (until the next reading says otherwise).
 */
fun Readout.read(r: BatteryReading, was: Stretch, next: Stretch): Readout {
    val start = if (sinceMs == 0L) copy(sinceMs = r.atMs) else this
    val before = start.last ?: return start.copy(last = r, lastStretch = next)
    val gap = r.atMs - before.atMs
    val heard = if (gap > 0L) when (was) {
        Stretch.ScreenOn, Stretch.ScreenOff -> start.copy(heardMs = start.heardMs + gap)
        Stretch.Elsewhere -> start.copy(deafMs = start.deafMs + gap)
        else -> start
    } else start
    return heard.counted(before, r, was).copy(last = r, lastStretch = next)
}

/** Adds the battery used between [before] and [r] to [was]'s tally, unless it can't be counted. */
private fun Readout.counted(before: BatteryReading, r: BatteryReading, was: Stretch): Readout {
    val start = this
    val drained = drainBetween(before, r)
    val tally = if (drained == null) null else DrainTally(r.atMs - before.atMs, drained)
    val counted = when {
        tally == null -> start
        was == Stretch.Home -> start.copy(home = start.home + tally)
        was == Stretch.Elsewhere -> start.copy(elsewhere = start.elsewhere + tally)
        was == Stretch.ScreenOn -> start.copy(screenOn = start.screenOn + tally)
        was == Stretch.ScreenOff -> start.copy(screenOff = start.screenOff + tally)
        else -> start
    }
    return counted
}

fun Readout.spent(state: RoamState, ms: Long): Readout = if (ms <= 0L) this else when (state) {
    RoamState.About -> copy(aboutMs = aboutMs + ms)
    RoamState.Asleep -> copy(asleepMs = asleepMs + ms)
    RoamState.Away -> copy(awayMs = awayMs + ms)
}

fun Readout.frame(body: String, intervalNs: Long, hz: Float = 0f): Readout =
    copy(bodies = bodies + (body to (bodies[body] ?: FrameTally()).frame(intervalNs, hz)))

fun Readout.drew(body: String, spentNs: Long): Readout =
    copy(bodies = bodies + (body to (bodies[body] ?: FrameTally()).drew(spentNs)))

/** Adds frames gathered elsewhere (ReadoutKeeper keeps them in a plain map between saves, to spare the frame loop). */
fun Readout.withFrames(more: Map<String, FrameTally>): Readout =
    if (more.isEmpty()) this else copy(bodies = (bodies.keys + more.keys).associateWith { (bodies[it] ?: FrameTally()) + (more[it] ?: FrameTally()) })

/** Starts counting again from [nowMs], keeping only the last reading so the next stretch still counts. */
fun Readout.reset(nowMs: Long): Readout = Readout(sinceMs = nowMs, last = last, lastStretch = lastStretch, tourAt = tourAt, tour = tour)

/** A new smoothness tour: the last one's results go. */
fun Readout.tourStarted(nowMs: Long): Readout = copy(tourAt = nowMs, tour = emptyMap())

fun Readout.withTourFrames(more: Map<String, FrameTally>): Readout =
    if (more.isEmpty()) this else copy(tour = (tour.keys + more.keys).associateWith { (tour[it] ?: FrameTally()) + (more[it] ?: FrameTally()) })

fun Readout.appStarted(): Readout = copy(appStarts = appStarts + 1)

fun Readout.listenerStarted(): Readout = copy(listenerStarts = listenerStarts + 1)

// ---- Saved as plain lines: "key=value", one body per "body=" line. Labels never hold "|" or a newline.

fun Readout.encode(): String {
    val lines = ArrayList<String>()
    lines += "since=$sinceMs"
    lines += "home=${home.ms}|${home.percent}"
    lines += "elsewhere=${elsewhere.ms}|${elsewhere.percent}"
    lines += "screenon=${screenOn.ms}|${screenOn.percent}"
    lines += "screenoff=${screenOff.ms}|${screenOff.percent}"
    lines += "split=$aboutMs|$asleepMs|$awayMs"
    last?.let { lines += "last=${it.atMs}|${it.level}|${it.counter}|${it.plugged}" }
    lines += "stretch=${lastStretch.name}"
    lines += "access=$heardMs|$deafMs|$appStarts|$listenerStarts"
    lines += "tourat=$tourAt"
    for ((name, t) in tour) lines += "tourbody=$name|${t.frames}|${t.ns}|${t.slow}|${t.stutters}|${t.drawNs}|${t.draws}|${t.paceFrames}|${t.lowHzNs}"
    for ((name, t) in bodies) lines += "body=$name|${t.frames}|${t.ns}|${t.slow}|${t.stutters}|${t.drawNs}|${t.draws}|${t.paceFrames}|${t.lowHzNs}"
    return lines.joinToString("\n")
}

/** Reads what [encode] wrote. Anything it can't read is left out, so a damaged file starts fresh. */
fun decodeReadout(text: String?): Readout {
    if (text.isNullOrBlank()) return Readout()
    var r = Readout()
    val bodies = LinkedHashMap<String, FrameTally>()
    val tour = LinkedHashMap<String, FrameTally>()
    fun tally(v: List<String>) = FrameTally(
        v[1].toLong(), v[2].toLong(), v[3].toLong(), v[4].toLong(), v[5].toLong(), v[6].toLong(),
        v.getOrNull(7)?.toDouble() ?: 0.0, v.getOrNull(8)?.toLong() ?: 0L,
    )
    for (line in text.lines()) {
        val eq = line.indexOf('=')
        if (eq <= 0) continue
        val key = line.substring(0, eq)
        val v = line.substring(eq + 1).split('|')
        try {
            when (key) {
                "since" -> r = r.copy(sinceMs = v[0].toLong())
                "home" -> r = r.copy(home = DrainTally(v[0].toLong(), v[1].toDouble()))
                "elsewhere" -> r = r.copy(elsewhere = DrainTally(v[0].toLong(), v[1].toDouble()))
                "screenon" -> r = r.copy(screenOn = DrainTally(v[0].toLong(), v[1].toDouble()))
                "screenoff" -> r = r.copy(screenOff = DrainTally(v[0].toLong(), v[1].toDouble()))
                "split" -> r = r.copy(aboutMs = v[0].toLong(), asleepMs = v[1].toLong(), awayMs = v[2].toLong())
                "last" -> r = r.copy(last = BatteryReading(v[0].toLong(), v[1].toInt(), v[2].toLong(), v[3].toBoolean()))
                "stretch" -> r = r.copy(lastStretch = Stretch.valueOf(v[0]))
                "access" -> r = r.copy(heardMs = v[0].toLong(), deafMs = v[1].toLong(), appStarts = v[2].toInt(), listenerStarts = v[3].toInt())
                // Bodies saved before 0.27.3 have no pace or screen rate.
                "body" -> bodies[v[0]] = tally(v)
                "tourat" -> r = r.copy(tourAt = v[0].toLong())
                "tourbody" -> tour[v[0]] = tally(v)
            }
        } catch (e: RuntimeException) {
            // Skip a line it can't read.
        }
    }
    return r.copy(bodies = bodies, tour = tour)
}

// ---- In words, for the testing screen and for copying into a message to Claude.

/** "2 h 10 min", "25 min", "under a minute". */
fun spanText(ms: Long): String {
    val minutes = ms / 60_000L
    return when {
        minutes < 1 -> "under a minute"
        minutes < 60 -> "$minutes min"
        else -> if (minutes % 60 == 0L) "${minutes / 60} h" else "${minutes / 60} h ${minutes % 60} min"
    }
}

private fun oneDecimal(x: Double): String = String.format(Locale.US, "%.1f", x)

private fun percentOf(part: Long, whole: Long): Long = if (whole <= 0L) 0L else (part * 100.0 / whole).roundToLong()

/** How long a full charge would last at [perHour] percent an hour. */
fun fullChargeText(perHour: Double): String {
    if (perHour <= 0.0) return "a very long time"
    val hours = 100.0 / perHour
    return if (hours < 48) "about ${hours.roundToLong()} hours" else "about ${oneDecimal(hours / 24)} days"
}

private fun tallyLine(label: String, t: DrainTally): String {
    val rate = t.perHour()
    return if (rate == null) {
        "$label: not enough yet (${spanText(t.ms)} on battery so far)."
    } else {
        "$label: ${oneDecimal(rate)}% an hour, over ${spanText(t.ms)} on battery."
    }
}

/** The readout as lines. [clock] writes a time ("Nov 25, 9:40 PM"). */
fun describeReadout(r: Readout, clock: (Long) -> String): List<String> {
    val lines = ArrayList<String>()
    lines += if (r.sinceMs > 0L) "Counting since ${clock(r.sinceMs)}." else "Nothing counted yet."

    lines += "Battery"
    lines += tallyLine("On the critter's screen", r.home)
    if (r.screenOn.ms > 0L || r.screenOff.ms > 0L) {
        lines += tallyLine("Other apps, screen on", r.screenOn)
        lines += tallyLine("Screen off", r.screenOff)
    }
    if (r.elsewhere.ms > 0L || (r.screenOn.ms == 0L && r.screenOff.ms == 0L)) {
        val label = if (r.screenOn.ms > 0L || r.screenOff.ms > 0L) "Elsewhere, screen on or off not known" else "Everything else (other apps, screen off)"
        lines += tallyLine(label, r.elsewhere)
    }
    // The fair comparison: the critter's screen against other apps with the screen on.
    val homeRate = r.home.perHour()
    val onRate = r.screenOn.perHour()
    if (homeRate != null && onRate != null) {
        val diff = homeRate - onRate
        lines += when {
            abs(diff) < 0.5 -> "The critter's screen uses about the same as other apps with the screen on."
            diff > 0 -> "The critter's screen uses ${oneDecimal(diff)}% an hour more than other apps with the screen on."
            else -> "The critter's screen uses ${oneDecimal(-diff)}% an hour less than other apps with the screen on."
        }
    }
    val others = r.elsewhere + r.screenOn + r.screenOff
    val all = r.home + others
    val allRate = if (r.home.ms > 0L && others.ms > 0L) all.perHour() else null
    if (allRate != null) {
        lines += "Altogether: ${oneDecimal(allRate)}% an hour, so a full charge would last ${fullChargeText(allRate)}."
    }
    if (r.home.ms in 1 until SETTLED_TALLY_MS) {
        lines += "Rough until it has a few hours on the critter's screen. Time spent charging isn't counted."
    }

    val away = r.heardMs + r.deafMs
    if (away > 0L || r.appStarts > 0 || r.listenerStarts > 0) {
        lines += "Notification access"
        if (away > 0L) {
            lines += "Running ${percentOf(r.heardMs, away)}% of the time away from the critter's screen " +
                "(${spanText(away)} counted). The rest of the time Android had stopped it, or it was off."
        }
        lines += "The app started ${r.appStarts} ${if (r.appStarts == 1) "time" else "times"}, " +
            "notification access ${r.listenerStarts} ${if (r.listenerStarts == 1) "time" else "times"}. " +
            "Each start after the first means it had been stopped (or the phone restarted)."
    }

    val roamed = r.aboutMs + r.asleepMs + r.awayMs
    if (roamed > 0L) {
        lines += "Where it was"
        lines += "While free to roam (${spanText(roamed)}): about ${percentOf(r.aboutMs, roamed)}%, " +
            "asleep ${percentOf(r.asleepMs, roamed)}%, away ${percentOf(r.awayMs, roamed)}%."
    }

    lines += "Smoothness while it's about"
    val shown = r.bodies.filter { it.value.frames >= 30 }.entries.sortedByDescending { it.value.ns }
    if (shown.isEmpty()) {
        lines += "No frames yet. They're counted while it's about on the home screen."
    } else {
        for ((name, t) in shown) {
            val draw = if (t.draws > 0) "; drawing it takes ${oneDecimal(t.drawNs / 1e6 / t.draws)} ms a frame" else ""
            val pace = t.pace()?.let { ", ${(it * 100).roundToLong()}% of the screen's pace" } ?: ""
            // Left out when it rounds to 0% (0.27.5: it said "the screen at 60 Hz 0% of the time").
            val low = if (percentOf(t.lowHzNs, t.ns) > 0L) " (the screen at 60 Hz ${percentOf(t.lowHzNs, t.ns)}% of the time)" else ""
            lines += "$name: ${t.perSecond().roundToLong()} frames a second$pace$low, ${oneDecimal(t.slow * 100.0 / t.frames)}% slow, " +
                "${oneDecimal(t.stutters * 100.0 / t.frames)}% stutters$draw (${spanText(t.ns / 1_000_000L)})."
        }
        lines += "Slow means a frame took longer than 1/40 of a second; a stutter, longer than 1/20. " +
            "The pace is how many of the frames the screen could show it drew: 100% is perfectly smooth."
    }
    return lines
}

/**
 * The smoothness tour's results, least smooth first (0.27.5). Each body had about 30 seconds on screen
 * while it was about; [total] is how many bodies the tour has.
 */
fun describeTour(r: Readout, total: Int, clock: (Long) -> String): List<String> {
    if (r.tourAt == 0L) return emptyList()
    val lines = ArrayList<String>()
    val done = r.tour.filter { it.value.frames >= 30 }
    lines += "Smoothness tour"
    lines += "Run ${clock(r.tourAt)}: ${done.size} of $total bodies, least smooth first."
    val order = done.entries.sortedWith(compareBy({ it.value.pace() ?: 2.0 }, { it.value.perSecond() }))
    for ((name, t) in order) {
        val pace = t.pace()?.let { "${(it * 100).roundToLong()}% of the screen's pace, " } ?: ""
        val low = if (t.ns > 0 && t.lowHzNs * 100 / t.ns >= 1) " (the screen at 60 Hz ${percentOf(t.lowHzNs, t.ns)}% of the time)" else ""
        val draw = if (t.draws > 0) ", drawing ${oneDecimal(t.drawNs / 1e6 / t.draws)} ms" else ""
        lines += "$name: $pace${t.perSecond().roundToLong()} frames a second$low, ${oneDecimal(t.slow * 100.0 / t.frames)}% slow$draw."
    }
    return lines
}

/** One of Android's records of the app stopping (0.27.5): when, why in words, whether on screen, memory used. */
data class StopInfo(val atMs: Long, val why: String, val onScreen: Boolean, val memoryKb: Long)

/**
 * Android's records of the app stopping, grouped by why, most common first (0.27.5). On the A15 the app
 * started 101 times in five and a half days with its battery set to Unrestricted; this says what stopped it.
 */
fun describeStops(stops: List<StopInfo>, clock: (Long) -> String): List<String> {
    if (stops.isEmpty()) return listOf("Android has no record of it stopping.")
    val lines = ArrayList<String>()
    val first = stops.minOf { it.atMs }; val last = stops.maxOf { it.atMs }
    lines += "Android's last ${stops.size} ${if (stops.size == 1) "record" else "records"}, ${clock(first)} to ${clock(last)}:"
    for ((why, group) in stops.groupBy { it.why }.entries.sortedByDescending { it.value.size }) {
        val shown = group.count { it.onScreen }
        val where = when (shown) {
            0 -> "all in the background"
            group.size -> "all with the critter on screen"
            else -> "$shown with the critter on screen"
        }
        val mem = group.map { it.memoryKb }.filter { it > 0L }.sorted()
        val memory = when {
            mem.isEmpty() -> ""
            mem.first() / 1024 == mem.last() / 1024 -> "; the app was using ${mem.first() / 1024} MB"
            else -> "; the app was using ${mem.first() / 1024} to ${mem.last() / 1024} MB"
        }
        lines += "${group.size} × ${why.replaceFirstChar { it.uppercase() }} ($where)$memory."
    }
    return lines
}

/** The headings in [describeReadout], so the screen can show them as headings. */
val READOUT_HEADINGS = setOf("Battery", "Notification access", "Where it was", "Smoothness while it's about", "Smoothness tour", "Why it stopped", "Right now")
