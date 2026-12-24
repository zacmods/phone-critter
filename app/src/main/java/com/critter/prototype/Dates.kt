package com.critter.prototype

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

// Knows when (0.29): the days named in what the owner told it ("my appointment is Thursday at 3"),
// worked out from the day it was told, and said back against today ("That's tomorrow, Thursday, Dec 24").
// Also how long ago it was told, and which day "what did you do on Monday?" means.
// Pure Kotlin (java.time), so the logic tests can check it.

/** A day named in something the owner said. [yearly]: a birthday or holiday, which comes round again. */
data class NamedDay(val date: LocalDate, val yearly: Boolean)

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private val months = listOf(
    "january" to 1, "february" to 2, "march" to 3, "april" to 4, "may" to 5, "june" to 6, "july" to 7, "august" to 8,
    "september" to 9, "october" to 10, "november" to 11, "december" to 12,
    "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "jun" to 6, "jul" to 7, "aug" to 8, "sep" to 9, "sept" to 9, "oct" to 10,
    "nov" to 11, "dec" to 12,
)
private val monthNames = months.map { it.first }.sortedByDescending { it.length }.joinToString("|")
private fun monthOf(word: String): Int? = months.firstOrNull { it.first.equals(word.trimEnd('.'), ignoreCase = true) }?.second

// Short forms that are also ordinary words ("sun", "sat", "wed") are left out.
private val weekdays = listOf(
    "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY, "wednesday" to DayOfWeek.WEDNESDAY, "thursday" to DayOfWeek.THURSDAY,
    "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY, "sunday" to DayOfWeek.SUNDAY,
    "mon" to DayOfWeek.MONDAY, "tues" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY, "thurs" to DayOfWeek.THURSDAY,
    "thur" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY, "fri" to DayOfWeek.FRIDAY,
)
private val weekdayNames = weekdays.map { it.first }.sortedByDescending { it.length }.joinToString("|")
private fun weekdayOf(word: String): DayOfWeek? = weekdays.firstOrNull { it.first.equals(word.trimEnd('.'), ignoreCase = true) }?.second

private val numberWords = mapOf("a" to 1, "an" to 1, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
    "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "couple of" to 2, "few" to 3)

private val holidays = listOf(
    rx("""\bchristmas eve\b""") to (12 to 24),
    rx("""\b(?:christmas|xmas)(?: day)?\b""") to (12 to 25),
    rx("""\bnew year'?s eve\b""") to (12 to 31),
    rx("""\bnew year'?s(?: day)?\b""") to (1 to 1),
    rx("""\bhalloween\b""") to (10 to 31),
    rx("""\bvalentine'?s(?: day)?\b""") to (2 to 14),
)
private val yearlyWords = rx("""\b(?:birthday|bday|b-day|anniversary)\b""")

private const val ORD = """(?:st|nd|rd|th)?"""
private val dayAfterTomorrow = rx("""\bday after tomorrow\b""")
private val tomorrow = rx("""\b(?:tomorrow|tmrw|tmw)\b""")
private val today = rx("""\b(?:today|tonight|this (?:morning|afternoon|evening))\b""")
private val yesterday = rx("""\b(?:yesterday|last night)\b""")
private val inSome = rx("""\bin (\d{1,3}|a|an|one|two|three|four|five|six|seven|eight|nine|ten|a couple of|a few) (days?|weeks?)\b""")
private val weekFromNow = rx("""\ba week from (?:today|now)\b""")
private val weekday = rx("""\b(?:(next|this|on|last) )?($weekdayNames)\.?\b""")
private val monthDay = rx("""\b($monthNames)\.? (\d{1,2})$ORD(?:,? (\d{4}))?\b""")
private val dayMonth = rx("""\b(\d{1,2})$ORD (?:of )?($monthNames)\.?(?:,? (\d{4}))?\b""")
// Not "1/2 cup" or "3/4 inch".
private val slashDate = rx(
    """(?<![\d/])(\d{1,2})/(\d{1,2})(?:/(\d{2}|\d{4}))?(?![\d/])""" +
        """(?! ?(?:cups?|tsp|tbsp|teaspoons?|tablespoons?|inch|inches|ft|feet|miles?|lbs?|pounds?|oz|ounces?|kg|g\b|ml|liters?|litres?|of\b))"""
)
private val theNth = rx("""\b(?:on )?the (\d{1,2})(?:st|nd|rd|th)\b""")

private fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? = try {
    LocalDate.of(year, month, day)
} catch (e: Exception) {
    null
}

/** The first of [month]/[day] on or after [from]; this year's if not passed yet, otherwise next year's. */
private fun nextMonthDay(month: Int, day: Int, from: LocalDate): LocalDate? {
    val thisYear = dateOrNull(from.year, month, day) ?: return if (month == 2 && day == 29) dateOrNull(from.year + 1, 2, 28) else null
    return if (thisYear.isBefore(from)) dateOrNull(from.year + 1, month, day) ?: thisYear.plusYears(1) else thisYear
}

/**
 * The day named in [said], counted from [told], the day it was said. "Thursday" said on a Monday is
 * that Thursday; "next Thursday" is the Thursday of the following week (weeks start on Monday).
 * A date without a year is the next one from [told]. Null when it names no day.
 */
fun findDay(said: String, told: LocalDate): NamedDay? {
    val yearly = yearlyWords.containsMatchIn(said)
    data class Hit(val at: Int, val date: LocalDate, val yearly: Boolean = false)
    val hits = ArrayList<Hit>()

    dayAfterTomorrow.find(said)?.let { hits += Hit(it.range.first, told.plusDays(2)) }
    tomorrow.find(said)?.takeIf { dayAfterTomorrow.find(said)?.range?.contains(it.range.first) != true }?.let { hits += Hit(it.range.first, told.plusDays(1)) }
    today.find(said)?.let { hits += Hit(it.range.first, told) }
    yesterday.find(said)?.let { hits += Hit(it.range.first, told.minusDays(1)) }
    inSome.find(said)?.let { m ->
        val n = m.groupValues[1].lowercase().let { it.toIntOrNull() ?: numberWords[it.removePrefix("a ").trim()] ?: numberWords[it] ?: 1 }
        val days = if (m.groupValues[2].startsWith("week", ignoreCase = true)) n * 7L else n.toLong()
        hits += Hit(m.range.first, told.plusDays(days))
    }
    weekFromNow.find(said)?.let { hits += Hit(it.range.first, told.plusDays(7)) }
    weekday.find(said)?.let { m ->
        val day = weekdayOf(m.groupValues[2]) ?: return@let
        val date = when (m.groupValues[1].lowercase()) {
            "next" -> told.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays((day.value - 1).toLong())
            "last" -> told.with(TemporalAdjusters.previous(day))
            else -> told.with(TemporalAdjusters.nextOrSame(day))
        }
        hits += Hit(m.range.first, date)
    }
    monthDay.find(said)?.let { m ->
        val month = monthOf(m.groupValues[1]) ?: return@let
        val day = m.groupValues[2].toInt()
        val date = m.groupValues[3].toIntOrNull()?.let { dateOrNull(it, month, day) } ?: nextMonthDay(month, day, told)
        // "may" is also an ordinary word, so "May 5" needs its number, which this pattern has.
        if (date != null) hits += Hit(m.range.first, date, yearly = m.groupValues[3].isEmpty())
    }
    dayMonth.find(said)?.let { m ->
        val month = monthOf(m.groupValues[2]) ?: return@let
        val day = m.groupValues[1].toInt()
        val date = m.groupValues[3].toIntOrNull()?.let { dateOrNull(it, month, day) } ?: nextMonthDay(month, day, told)
        if (date != null) hits += Hit(m.range.first, date, yearly = m.groupValues[3].isEmpty())
    }
    slashDate.find(said)?.let { m ->
        val month = m.groupValues[1].toInt()
        val day = m.groupValues[2].toInt()
        if (month in 1..12 && day in 1..31) {
            val year = m.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            val date = if (year != null) dateOrNull(year, month, day) else nextMonthDay(month, day, told)
            if (date != null) hits += Hit(m.range.first, date, yearly = year == null)
        }
    }
    theNth.find(said)?.let { m ->
        val day = m.groupValues[1].toInt()
        if (day in 1..31) {
            var date: LocalDate? = null
            var month = told.withDayOfMonth(1)
            while (date == null && month.isBefore(told.plusMonths(3))) {
                date = dateOrNull(month.year, month.monthValue, day)?.takeIf { !it.isBefore(told) }
                month = month.plusMonths(1)
            }
            if (date != null) hits += Hit(m.range.first, date)
        }
    }
    for ((pattern, md) in holidays) {
        pattern.find(said)?.let { m -> nextMonthDay(md.first, md.second, told)?.let { hits += Hit(m.range.first, it, yearly = true) } }
    }
    val first = hits.minByOrNull { it.at } ?: return null
    // A plain date with no year ("March 3") only comes round again if it's a birthday or a holiday.
    val holiday = holidays.any { it.first.containsMatchIn(said) }
    return NamedDay(first.date, first.yearly && (yearly || holiday))
}

/** The local day of a moment. */
fun dayOf(at: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

/** "Thursday, Dec 24", with the year when it isn't [today]'s. */
fun dayName(date: LocalDate, today: LocalDate): String {
    val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
    val month = date.month.getDisplayName(TextStyle.SHORT, Locale.US)
    val year = if (date.year != today.year) ", ${date.year}" else ""
    return "$weekday, $month ${date.dayOfMonth}$year"
}

/** "in 4 days", "in about 3 weeks", "about 2 months ago". */
private fun span(days: Long): String {
    val n = kotlin.math.abs(days)
    val words = when {
        n == 1L -> "1 day"
        n <= 13 -> "$n days"
        n <= 60 -> "about ${(n + 3) / 7} weeks"
        n < 548 -> "about ${(n + 15) / 30} months"
        else -> "about ${(n + 182) / 365} years"
    }
    return if (days >= 0) "in $words" else "$words ago"
}

/** When [day] is, against [today]: a yearly day moves on to its next time round. */
fun upcoming(day: NamedDay, today: LocalDate): LocalDate =
    if (day.yearly && day.date.isBefore(today)) nextMonthDay(day.date.monthValue, day.date.dayOfMonth, today) ?: day.date else day.date

/** "That's tomorrow, Thursday, Dec 24." or "That was Friday, Dec 18, 5 days ago." */
fun daySentence(day: NamedDay, today: LocalDate): String {
    val date = upcoming(day, today)
    val days = ChronoUnit.DAYS.between(today, date)
    val name = dayName(date, today)
    return when {
        days == 0L -> "That's today."
        days == 1L -> "That's tomorrow, $name."
        days == -1L -> "That was yesterday, $name."
        days > 0 -> "That's $name, ${span(days)}."
        else -> "That was $name, ${span(days)}."
    }
}

/** "4 days", "1 day", "today": for "how many days until...". */
fun daysToGo(day: NamedDay, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, upcoming(day, today))
    return when {
        days == 0L -> "It's today"
        days == 1L -> "1 day: it's tomorrow"
        days > 1 -> "$days days"
        days == -1L -> "That was yesterday"
        else -> "That was ${-days} days ago"
    }
}

/** How long ago it was told: null for today, otherwise "yesterday", "on Monday" or "on Dec 3". */
fun toldWhen(toldAt: Long, now: Long, zone: ZoneId): String? {
    val told = dayOf(toldAt, zone)
    val today = dayOf(now, zone)
    val days = ChronoUnit.DAYS.between(told, today)
    return when {
        days <= 0L -> null
        days == 1L -> "yesterday"
        days <= 6L -> "on ${told.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}"
        else -> {
            val month = told.month.getDisplayName(TextStyle.SHORT, Locale.US)
            val year = if (told.year != today.year) ", ${told.year}" else ""
            "on $month ${told.dayOfMonth}$year"
        }
    }
}

// ---- What it did on another day ----

private val didOn = rx(
    """^what (?:did|have) you (?:do|done|been doing|been up to)(?: for me)? (yesterday|the day before yesterday|""" +
        """(?:on |last )?(?:$weekdayNames))$"""
)

/** "What did you do yesterday?" → 1, "...on Monday?" → days back to the last Monday. Null for anything else. */
fun parseDeedsDay(input: String, today: LocalDate): Int? {
    val m = didOn.find(cleanRequest(input)) ?: return null
    val said = m.groupValues[1].lowercase()
    return when {
        said == "yesterday" -> 1
        said == "the day before yesterday" -> 2
        else -> {
            val day = weekdayOf(said.removePrefix("on ").removePrefix("last ").trim()) ?: return null
            val back = ChronoUnit.DAYS.between(today.with(TemporalAdjusters.previous(day)), today).toInt()
            back
        }
    }
}

/** What it did on the day [daysBack] before [today]. */
fun answerDeedsOn(deeds: List<Deed>, daysBack: Int, today: LocalDate, zone: ZoneId, clock: (Long) -> String): String {
    val day = today.minusDays(daysBack.toLong())
    val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val then = deeds.filter { it.at in start until end }.sortedBy { it.at }
    val weekday = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
    val name = when {
        daysBack == 1 -> "yesterday"
        daysBack < 7 -> "on $weekday"
        else -> "last $weekday"
    }
    val title = name.replaceFirstChar { it.uppercase() }
    return when {
        then.isEmpty() -> "Nothing $name."
        then.size == 1 -> "One thing $name: ${lowerFirstWord(then[0].what)}, at ${clock(then[0].at)}."
        then.size <= 3 -> "$title I ${joinWords(then.map { lowerFirstWord(it.what) })}."
        else -> "${then.size} things $name. The last three: I ${joinWords(then.takeLast(3).map { lowerFirstWord(it.what) })}. " +
            "The rest are in Controls, under Memory."
    }
}

private fun lowerFirstWord(s: String) = s.replaceFirstChar { it.lowercase() }

private fun joinWords(items: List<String>): String = when (items.size) {
    0 -> ""
    1 -> items[0]
    2 -> "${items[0]} and ${items[1]}"
    else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
}
