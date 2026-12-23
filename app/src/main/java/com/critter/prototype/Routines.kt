package com.critter.prototype

import java.util.Calendar
import java.util.TimeZone

// Routines and rituals: the critter learns roughly when its owner's day starts and ends, and marks
// those moments. No Android code in here, so it can be tested on any computer.
//
// How it learns: when notification access is on, the critter hears the phone being unlocked and
// switched off (from 0.11), so "away" means the phone wasn't in use. Without it, it only knows when
// its own home screen is showing. A long stretch away that starts in the evening and ends in the
// morning is a night's sleep. Quick visits in the middle of
// the night (checking the time) don't split it. The middle value of the last two weeks of nights
// becomes "your" bedtime and wake-up time.
//
// Rules from the concept doc and the visual direction:
// - Each ritual happens at most once a day, and never interrupts.
// - It's glad to see you, but never says it missed you: missing you would be guilt in disguise.
// - Nothing in "Let me be" or privacy mode. Privacy mode means it doesn't learn, either.
// - What it learns lives in the encrypted memory, shows in the Memory section, and goes with
//   "Forget everything".

/** One night's sleep, as the critter saw it. [day] is the morning's date (yyyymmdd). Minutes count from midnight. */
data class Night(val day: Int, val bedMinute: Int, val wakeMinute: Int)

/** What the routines keep in memory. Times are wall-clock milliseconds; 0 means "not yet". */
data class RoutineMemory(
    val nights: List<Night> = emptyList(),
    /** When the owner last left the critter's screen. */
    val lastSeenAt: Long = 0L,
    /** When the current stretch away began, not counting quick visits in the night. */
    val restStartAt: Long = 0L,
    /** When the owner last came back to the critter's screen. */
    val lastResumeAt: Long = 0L,
    /** The day of the last morning greeting (yyyymmdd). */
    val morningDay: Int = 0,
    /** The evening of the last bedtime ritual (yyyymmdd). */
    val bedtimeDay: Int = 0,
    /** A night ended on this morning (yyyymmdd) and its greeting hasn't been given yet. */
    val greetDay: Int = 0,
    /** When a welcome-back became due, waiting for the owner to reach the home screen. */
    val welcomeAt: Long = 0L,
)

const val NIGHTS_KEPT = 14
const val NIGHTS_TO_LEARN = 3
const val DEFAULT_BED_MINUTE = 22 * 60 + 30
const val DEFAULT_WAKE_MINUTE = 7 * 60
private const val HOUR = 60L * 60 * 1000
private const val QUICK_VISIT_MILLIS = 10L * 60 * 1000
const val WELCOME_BACK_AFTER_MILLIS = 2 * HOUR

/** The owner's usual day. [learned] is false until there are enough nights; until then it uses defaults. */
data class Routine(val nights: Int, val bedMinute: Int, val wakeMinute: Int) {
    val learned: Boolean get() = nights >= NIGHTS_TO_LEARN
}

private fun calendarAt(millis: Long, zone: TimeZone): Calendar =
    Calendar.getInstance(zone).apply { timeInMillis = millis }

/** The date as one number, like 20261111. */
fun dayNumber(millis: Long, zone: TimeZone): Int {
    val c = calendarAt(millis, zone)
    return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
}

fun minuteOfDay(millis: Long, zone: TimeZone): Int {
    val c = calendarAt(millis, zone)
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

/** Which evening a moment belongs to: before noon counts as the night before. */
fun eveningDay(millis: Long, zone: TimeZone): Int =
    if (minuteOfDay(millis, zone) < 12 * 60) dayNumber(millis - 12 * HOUR, zone) else dayNumber(millis, zone)

/**
 * A stretch away from [start] to [end] counts as a night's sleep if it lasts 4 to 16 hours,
 * starts between 6 PM and 4 AM, and ends between 4 AM and 1 PM.
 * Night-shift sleep doesn't fit this yet.
 */
fun nightFrom(start: Long, end: Long, zone: TimeZone): Night? {
    val length = end - start
    if (length < 4 * HOUR || length > 16 * HOUR) return null
    if (!couldStartNight(start, zone)) return null
    val endHour = minuteOfDay(end, zone) / 60
    if (endHour !in 4..12) return null
    return Night(dayNumber(end, zone), minuteOfDay(start, zone), minuteOfDay(end, zone))
}

/** Between 6 PM and 4 AM: when a night's sleep can begin. */
private fun couldStartNight(start: Long, zone: TimeZone): Boolean {
    val hour = minuteOfDay(start, zone) / 60
    return hour in 18..23 || hour in 0..3
}

/** Adds [night], replacing one from the same morning, keeping the last [NIGHTS_KEPT]. */
fun addNight(nights: List<Night>, night: Night): List<Night> =
    (nights.filter { it.day != night.day } + night).sortedBy { it.day }.takeLast(NIGHTS_KEPT)

private fun middle(values: List<Int>): Int {
    val sorted = values.sorted()
    return sorted[(sorted.size - 1) / 2]
}

/**
 * The owner's usual bedtime and wake-up, from the middle value of their nights (a few odd
 * nights don't pull it around). Bedtimes are compared from noon, so 11 PM and 1 AM are 2 hours apart.
 */
fun learnRoutine(nights: List<Night>): Routine {
    if (nights.size < NIGHTS_TO_LEARN) return Routine(nights.size, DEFAULT_BED_MINUTE, DEFAULT_WAKE_MINUTE)
    val day = 24 * 60
    val bedFromNoon = middle(nights.map { (it.bedMinute + day - 12 * 60) % day })
    return Routine(nights.size, (bedFromNoon + 12 * 60) % day, middle(nights.map { it.wakeMinute }))
}

private fun inWindow(minute: Int, from: Int, to: Int): Boolean =
    if (from <= to) minute in from until to else minute >= from || minute < to

/** From an hour before the usual bedtime until the usual wake-up. The critter is calm and sleepy then. */
fun isBedtime(minute: Int, routine: Routine): Boolean =
    inWindow(minute, (routine.bedMinute - 60 + 24 * 60) % (24 * 60), routine.wakeMinute)

/** From an hour before the usual bedtime to three hours after: when plugging in means "goodnight". */
fun isSettlingTime(minute: Int, routine: Routine): Boolean =
    inWindow(minute, (routine.bedMinute - 60 + 24 * 60) % (24 * 60), (routine.bedMinute + 180) % (24 * 60))

/** From the usual bedtime itself to wake-up: a quick visit then is just checking the time. */
private fun isAsleepTime(minute: Int, routine: Routine): Boolean = inWindow(minute, routine.bedMinute, routine.wakeMinute)

enum class Ritual { Morning, WelcomeBack }

/** What changed when the owner came back, and which ritual is due, if any. */
data class Comeback(val memory: RoutineMemory, val ritual: Ritual?)

/** A welcome-back is only given if the owner reaches the home screen this soon after coming back. */
private const val WELCOME_WAITS_MILLIS = 15L * 60 * 1000

/**
 * The owner started using the phone again at [now]. Records a night if one just ended, and notes
 * which greeting is owed. The greeting itself waits for the home screen ([homeShown]).
 */
fun phoneOn(memory: RoutineMemory, now: Long, zone: TimeZone): RoutineMemory {
    val updated = memory.copy(lastResumeAt = now)
    val night = if (memory.restStartAt > 0L) nightFrom(memory.restStartAt, now, zone) else null
    if (night != null) {
        return updated.copy(
            nights = addNight(memory.nights, night),
            restStartAt = 0L,
            greetDay = if (memory.morningDay != night.day) night.day else memory.greetDay,
            welcomeAt = 0L,
        )
    }
    val away = if (memory.lastSeenAt > 0L) now - memory.lastSeenAt else 0L
    val nightTime = isBedtime(minuteOfDay(now, zone), learnRoutine(memory.nights))
    return if (away >= WELCOME_BACK_AFTER_MILLIS && !nightTime) updated.copy(welcomeAt = now) else updated
}

/**
 * The home screen is showing at [now]: gives an owed greeting, if any. The morning greeting is
 * owed for the rest of that day; a welcome-back only for a few minutes. [quiet] (Let me be, or
 * rituals switched off) holds them back without using them up.
 */
fun homeShown(memory: RoutineMemory, now: Long, zone: TimeZone, quiet: Boolean): Comeback {
    val welcomeFresh = memory.welcomeAt > 0L && now - memory.welcomeAt in 0L..WELCOME_WAITS_MILLIS
    val cleared = if (welcomeFresh) memory else memory.copy(welcomeAt = 0L)
    if (quiet) return Comeback(cleared, null)
    if (memory.greetDay != 0 && memory.greetDay == dayNumber(now, zone) && memory.morningDay != memory.greetDay) {
        return Comeback(cleared.copy(morningDay = memory.greetDay, greetDay = 0, welcomeAt = 0L), Ritual.Morning)
    }
    if (welcomeFresh) return Comeback(cleared.copy(welcomeAt = 0L), Ritual.WelcomeBack)
    return Comeback(cleared, null)
}

/**
 * Without the phone's on/off signals: the owner came back to the critter's home screen at [now].
 * Coming back to the home screen counts as picking up the phone.
 */
fun cameBack(memory: RoutineMemory, now: Long, zone: TimeZone, quiet: Boolean): Comeback =
    homeShown(phoneOn(memory, now, zone), now, zone, quiet)

/**
 * The owner left the critter's screen at [now]. A quick visit during the night (checking the
 * time) doesn't count as getting up, so the night's start is kept.
 */
fun wentAway(memory: RoutineMemory, now: Long, zone: TimeZone): RoutineMemory {
    val visit = now - memory.lastResumeAt
    val quickNightVisit = memory.restStartAt > 0L && memory.lastResumeAt > 0L &&
        couldStartNight(memory.restStartAt, zone) &&
        visit in 0L until QUICK_VISIT_MILLIS &&
        isAsleepTime(minuteOfDay(now, zone), learnRoutine(memory.nights))
    return memory.copy(lastSeenAt = now, restStartAt = if (quickNightVisit) memory.restStartAt else now)
}

/** True when plugging in now means "goodnight", and it hasn't said goodnight yet this evening. */
fun bedtimeDue(memory: RoutineMemory, now: Long, zone: TimeZone, plugged: Boolean, quiet: Boolean): Boolean =
    plugged && !quiet &&
        isSettlingTime(minuteOfDay(now, zone), learnRoutine(memory.nights)) &&
        memory.bedtimeDay != eveningDay(now, zone)

/** Marks tonight's goodnight as said. */
fun saidGoodnight(memory: RoutineMemory, now: Long, zone: TimeZone): RoutineMemory =
    memory.copy(bedtimeDay = eveningDay(now, zone))

/** A clock time like "7:05 AM". */
fun clockText(minute: Int): String {
    val hour = minute / 60
    val shown = if (hour % 12 == 0) 12 else hour % 12
    return "$shown:${(minute % 60).toString().padStart(2, '0')} ${if (hour < 12) "AM" else "PM"}"
}

// The words of the morning greeting, welcome back and goodnight are in Personality.kt.

/** What the critter has learned about your day, for the Memory section. */
fun describeRoutine(routine: RoutineMemory): String {
    val nights = routine.nights.size
    if (nights == 0) return "It hasn't learned your usual day yet."
    if (nights < NIGHTS_TO_LEARN) return "It's learning your usual day: $nights of $NIGHTS_TO_LEARN nights so far."
    val learned = learnRoutine(routine.nights)
    return "From the last $nights nights, it has learned you usually settle down around " +
        "${clockText(learned.bedMinute)} and get up around ${clockText(learned.wakeMinute)}."
}
