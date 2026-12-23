package com.critter.contract

// The one-way link between the Critter Fetcher helper and Critter.
//
// The Fetcher downloads public things the owner chose (weather for a typed-in city, news
// headlines) and offers them as a read-only report. Critter reads the report and sends nothing
// back: it never asks for anything, so nothing about the owner can travel this way.
// Only apps signed with the same key as the Fetcher can read the report (READ_PERMISSION).
//
// This file is identical in both apps (app/ and fetcher/), and devcheck makes sure it stays so.
// No Android code in here, so it can be tested on any computer.

object ReportContract {
    const val FETCHER_PACKAGE = "com.critter.fetcher"
    const val AUTHORITY = "com.critter.fetcher.report"
    const val REPORT_URI = "content://$AUTHORITY/report"
    const val READ_PERMISSION = "com.critter.permission.READ_FETCHED"
    val COLUMNS = arrayOf("kind", "text", "detail", "link", "time")
    const val KIND_PLACE = "place"
    const val KIND_WEATHER = "weather"
    const val KIND_HEADLINE = "headline"
    const val KIND_FETCHED = "fetched"
}

/** One news headline. [source] is the feed's name, like "NPR". */
data class Headline(val title: String, val source: String, val link: String)

/** One day's forecast as a short line, like "Rain, high 54°, low 41°". [day] is yyyymmdd at the place. */
data class DayWeather(val day: Int, val line: String)

/** Everything in one report. [fetchedAt] is wall-clock milliseconds. */
data class FetchedReport(
    val place: String?,
    val weather: List<DayWeather>,
    val headlines: List<Headline>,
    val fetchedAt: Long,
)

/** One row of the report, as the Fetcher hands it over. */
data class ReportRow(val kind: String, val text: String, val detail: String, val link: String, val time: Long)

fun reportToRows(report: FetchedReport): List<ReportRow> {
    val rows = ArrayList<ReportRow>()
    rows += ReportRow(ReportContract.KIND_FETCHED, "", "", "", report.fetchedAt)
    report.place?.let { rows += ReportRow(ReportContract.KIND_PLACE, it, "", "", 0L) }
    report.weather.forEach { rows += ReportRow(ReportContract.KIND_WEATHER, it.line, "", "", it.day.toLong()) }
    report.headlines.forEach { rows += ReportRow(ReportContract.KIND_HEADLINE, it.title, it.source, it.link, 0L) }
    return rows
}

/** Rows back into a report. Unknown kinds are skipped, so either app can be newer than the other. */
fun reportFromRows(rows: List<ReportRow>): FetchedReport = FetchedReport(
    place = rows.firstOrNull { it.kind == ReportContract.KIND_PLACE }?.text,
    weather = rows.filter { it.kind == ReportContract.KIND_WEATHER }.map { DayWeather(it.time.toInt(), it.text) },
    headlines = rows.filter { it.kind == ReportContract.KIND_HEADLINE }.map { Headline(it.text, it.detail, it.link) },
    fetchedAt = rows.firstOrNull { it.kind == ReportContract.KIND_FETCHED }?.time ?: 0L,
)

private fun flat(text: String): String = text.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

/** The report as text, one row per line, for the Fetcher's own storage. */
fun rowsToText(rows: List<ReportRow>): String =
    rows.joinToString("\n") { listOf(it.kind, flat(it.text), flat(it.detail), flat(it.link), it.time.toString()).joinToString("\t") }

fun rowsFromText(text: String): List<ReportRow> = text.lines().mapNotNull { line ->
    val parts = line.split('\t')
    if (parts.size != 5) return@mapNotNull null
    ReportRow(parts[0], parts[1], parts[2], parts[3], parts[4].toLongOrNull() ?: return@mapNotNull null)
}
