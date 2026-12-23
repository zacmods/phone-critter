package com.critter.prototype

import com.critter.contract.FetchedReport
import com.critter.contract.Headline

// Using what the Critter Fetcher helper brought: weather and headlines. Critter itself has no
// internet; the Fetcher is a separate app the owner installs and sets up (see ReportContract.kt).
// No Android code in here, so it can be tested on any computer.

/** Headlines older than this aren't news any more. */
private const val NEWS_FRESH_MILLIS = 24L * 60 * 60 * 1000

/** The forecast line for [day] (yyyymmdd), if the report has one. */
fun weatherFor(report: FetchedReport?, day: Int): String? = report?.weather?.firstOrNull { it.day == day }?.line

/** The headlines, if they were fetched within the last day. */
fun freshHeadlines(report: FetchedReport?, now: Long): List<Headline> =
    if (report == null || now - report.fetchedAt !in 0L..NEWS_FRESH_MILLIS) emptyList() else report.headlines

private val otherDay = Regex(
    """\b(tomorrow|tonight|weekend|week|monday|tuesday|wednesday|thursday|friday|saturday|sunday|next|later|yesterday)\b""",
)
private val weatherWord = Regex("""\b(weather|forecast|rain|raining|snow|snowing|temperature|cold|hot|warm|umbrella|jacket)\b""")

/** True for a question about today's weather here, like "what's the weather" or "do I need an umbrella". */
fun asksTodaysWeather(text: String): Boolean {
    val s = text.lowercase()
    return weatherWord.containsMatchIn(s) && !otherDay.containsMatchIn(s)
}

/** What the critter says about today's weather. */
fun weatherSay(report: FetchedReport?, day: Int): String? {
    val line = weatherFor(report, day) ?: return null
    val place = report?.place?.substringBefore(',')
    return (if (place.isNullOrBlank()) "Today: " else "Today in $place: ") + line.replaceFirstChar { it.lowercase() } + "."
}

/** "NPR", "NPR and BBC News", "NPR, BBC News and PBS". */
private fun sources(headlines: List<Headline>): String {
    val names = headlines.map { it.source }.filter { it.isNotBlank() }.distinct()
    return when (names.size) {
        0 -> "your news feeds"
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
    }
}

/** What the critter says before listing the headlines. */
fun newsSay(headlines: List<Headline>): String =
    if (headlines.isEmpty()) "I don't have any fresh headlines right now." else "Here's the latest from ${sources(headlines)}."
