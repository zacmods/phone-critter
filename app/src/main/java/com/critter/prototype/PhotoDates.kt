package com.critter.prototype

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

// Turns words like "last week" or "October" into a span of days, for fetching photos.
// No Android code in here, so it can be tested on any computer.

/**
 * A span of days. [start] is included and [end] is not.
 * Both are null for "the newest ones". [label] finishes the sentence "photos ...".
 */
data class PhotoRange(val start: LocalDate?, val end: LocalDate?, val label: String)

private val newestWords = setOf("recent", "recently", "latest", "newest", "new", "last", "most recent")
private val smallNumbers = mapOf("a" to 1, "one" to 1, "couple" to 2, "couple of" to 2, "two" to 2, "few" to 3, "three" to 3)

private val leadIn = Regex("""^(?:from|in|on|during|since|taken|the) """)
private val lastSpan = Regex("""^(?:last|past) (?:(\d+|a|one|couple of|couple|two|few|three) )?(day|week|month|year)s?$""")
private val daysAgo = Regex("""^(\d+) days? ago$""")
private val weekday = Regex("""^(last )?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)$""")
private val monthName = Regex(
    """^(last )?(january|jan|february|feb|march|mar|april|apr|may|june|jun|july|jul|august|aug|""" +
        """september|sept|sep|october|oct|november|nov|december|dec)(?: (?:of )?(\d{4}))?$"""
)
private val yearOnly = Regex("""^(19\d{2}|20\d{2})$""")

private fun pretty(day: DayOfWeek) = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
private fun pretty(month: Month) = month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

/** Null when [text] isn't a date phrase we understand. [weekStart] is Sunday in the US, Monday in most places. */
fun photoRange(text: String, today: LocalDate, weekStart: DayOfWeek): PhotoRange? {
    var s = text.lowercase().replace('’', '\'').replace(Regex("""[.!?,]"""), "").replace(Regex("""\s+"""), " ").trim()
    while (true) {
        val shorter = s.replace(leadIn, "").removeSuffix("'s").trim()
        if (shorter == s) break
        s = shorter
    }
    if (s.isEmpty()) return null

    val tomorrow = today.plusDays(1)
    val thisWeek = today.with(TemporalAdjusters.previousOrSame(weekStart))
    val thisMonth = today.withDayOfMonth(1)
    val thisYear = today.withDayOfYear(1)

    if (s in newestWords) return PhotoRange(null, null, "")
    when (s) {
        "today" -> return PhotoRange(today, tomorrow, "from today")
        "yesterday" -> return PhotoRange(today.minusDays(1), today, "from yesterday")
        "this week" -> return PhotoRange(thisWeek, tomorrow, "from this week")
        "last week" -> return PhotoRange(thisWeek.minusWeeks(1), thisWeek, "from last week")
        "this month" -> return PhotoRange(thisMonth, tomorrow, "from this month")
        "last month" -> return PhotoRange(thisMonth.minusMonths(1), thisMonth, "from last month")
        "this year" -> return PhotoRange(thisYear, tomorrow, "from this year")
        "last year" -> return PhotoRange(thisYear.minusYears(1), thisYear, "from last year")
    }

    lastSpan.find(s)?.let { m ->
        val amount = m.groupValues[1]
        val n = if (amount.isEmpty()) 1 else amount.toIntOrNull() ?: smallNumbers[amount] ?: return null
        if (n !in 1..1000) return null
        val unit = m.groupValues[2]
        val start = when (unit) {
            "day" -> today.minusDays(n.toLong())
            "week" -> today.minusWeeks(n.toLong())
            "month" -> today.minusMonths(n.toLong())
            else -> today.minusYears(n.toLong())
        }
        val span = if (n == 1) unit else "$n ${unit}s"
        return PhotoRange(start, tomorrow, "from the last $span")
    }

    daysAgo.find(s)?.let { m ->
        val n = m.groupValues[1].toIntOrNull() ?: return null
        if (n !in 0..10_000) return null
        val day = today.minusDays(n.toLong())
        return PhotoRange(day, day.plusDays(1), if (n == 1) "from 1 day ago" else "from $n days ago")
    }

    weekday.find(s)?.let { m ->
        val wanted = DayOfWeek.valueOf(m.groupValues[2].uppercase())
        val day = if (m.groupValues[1].isEmpty()) {
            today.with(TemporalAdjusters.previousOrSame(wanted))
        } else {
            today.with(TemporalAdjusters.previous(wanted))
        }
        return PhotoRange(day, day.plusDays(1), "from ${pretty(wanted)}")
    }

    monthName.find(s)?.let { m ->
        val index = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
            .indexOf(m.groupValues[2].take(3))
        if (index < 0) return null
        val month = Month.of(index + 1)
        val saidLast = m.groupValues[1].isNotEmpty()
        val year = m.groupValues[3].toIntOrNull() ?: when {
            month.value > today.monthValue -> today.year - 1
            month.value == today.monthValue && saidLast -> today.year - 1
            else -> today.year
        }
        val start = LocalDate.of(year, month, 1)
        return PhotoRange(start, start.plusMonths(1), "from ${pretty(month)} $year")
    }

    yearOnly.find(s)?.let { m ->
        val year = m.groupValues[1].toInt()
        if (year > today.year) return null
        val start = LocalDate.of(year, 1, 1)
        return PhotoRange(start, start.plusYears(1), "from $year")
    }

    return null
}

/** True when [text] reads as a date phrase at all, whatever today's date is. */
fun isPhotoDate(text: String): Boolean = photoRange(text, LocalDate.of(2999, 1, 1), DayOfWeek.MONDAY) != null
