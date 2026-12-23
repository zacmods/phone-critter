package com.critter.fetcher

import com.critter.contract.DayWeather
import com.critter.contract.FetchedReport
import com.critter.contract.Headline
import com.critter.contract.reportFromRows
import com.critter.contract.reportToRows
import com.critter.contract.rowsFromText
import com.critter.contract.rowsToText

private var failed = 0

private fun expect(name: String, actual: Any?, wanted: Any?) {
    if (actual != wanted) {
        failed++
        println("FAIL  $name\n      got:    $actual\n      wanted: $wanted")
    }
}

private fun throws(name: String, block: () -> Unit) {
    val threw = try { block(); false } catch (e: Exception) { true }
    expect(name, threw, true)
}

fun main() {
    // JSON
    expect("json: object", parseJson("""{"a": [1, 2.5, -3e2], "b": "x\"yé\n", "c": true, "d": null}"""),
        mapOf("a" to listOf(1.0, 2.5, -300.0), "b" to "x\"yé\n", "c" to true, "d" to null))
    expect("json: empty things", parseJson("""{"a": [], "b": {}}"""), mapOf("a" to emptyList<Any?>(), "b" to emptyMap<String, Any?>()))
    throws("json: unfinished") { parseJson("""{"a": [1, 2""") }
    throws("json: extra text") { parseJson("""{} x""") }
    throws("json: nonsense") { parseJson("""<html>""") }

    // Places
    val places = parsePlaces(
        """{"results":[{"id":1,"name":"Columbus","latitude":39.96118,"longitude":-82.99879,"country":"United States","admin1":"Ohio"},
           {"name":"Columbus","latitude":32.46,"longitude":-84.98,"country":"United States","admin1":"Georgia"},
           {"name":"Broken"}],"generationtime_ms":0.5}""",
    )
    expect("places: count", places.size, 2)
    expect("places: label", places[0].label, "Columbus, Ohio, United States")
    expect("places: where", places[1].latitude, 32.46)
    expect("places: none found", parsePlaces("""{"generationtime_ms":0.3}"""), emptyList<Place>())

    // Forecast
    val forecast = parseForecast(
        """{"latitude":39.96,"daily_units":{"temperature_2m_max":"°F"},"daily":{"time":["2026-11-12","2026-11-13"],
           "weather_code":[61,3],"temperature_2m_max":[54.4,48.6],"temperature_2m_min":[41.2,35.0],
           "precipitation_probability_max":[80,10]}}""",
    )
    expect("forecast: days", forecast, listOf(DayForecast(20261112, 61, 54.4, 41.2, 80), DayForecast(20261113, 3, 48.6, 35.0, 10)))
    expect("forecast: rain line", weatherLine(forecast[0]), "Rain, high 54°, low 41°, 80% chance of rain")
    expect("forecast: dry line", weatherLine(forecast[1]), "Cloudy, high 49°, low 35°")
    expect("forecast: snow", weatherLine(DayForecast(1, 73, 30.0, 20.0, 60)), "Snow, high 30°, low 20°, 60% chance of snow")
    expect("forecast: no chance given", weatherLine(DayForecast(1, 0, 70.0, 50.0, null)), "Clear, high 70°, low 50°")
    expect("forecast: unknown code", weatherWords(42), "Mixed weather")
    throws("forecast: missing") { parseForecast("""{"error":true,"reason":"bad"}""") }

    // Feeds
    val rss = """<?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0"><channel><title>NPR</title>
        <item><title>First &amp; foremost</title><link>https://npr.org/a</link></item>
        <item><title><![CDATA[Second <b>story</b>]]></title><link> https://npr.org/b </link></item>
        <item><title></title><link>https://npr.org/empty</link></item>
        </channel></rss>""".toByteArray()
    expect("rss", parseFeed(rss, "NPR"), listOf(Headline("First & foremost", "NPR", "https://npr.org/a"), Headline("Second story", "NPR", "https://npr.org/b")))
    val atom = """<?xml version="1.0"?><feed xmlns="http://www.w3.org/2005/Atom"><title>Blog</title>
        <entry><title>Atom one</title><link rel="self" href="https://x.org/self"/><link href="https://x.org/1"/></entry>
        </feed>""".toByteArray()
    expect("atom", parseFeed(atom, "Blog"), listOf(Headline("Atom one", "Blog", "https://x.org/1")))
    throws("feed: not xml") { parseFeed("not a feed".toByteArray(), "X") }
    val sneaky = """<?xml version="1.0"?><!DOCTYPE r [<!ENTITY x SYSTEM "file:///etc/passwd">]><rss><channel><item><title>&x;</title></item></channel></rss>"""
    val sneakyResult = try { parseFeed(sneaky.toByteArray(), "X") } catch (e: Exception) { emptyList() }
    expect("feed: never reads other files", sneakyResult.none { it.title.contains("root") }, true)
    expect("feed address: ok", isFeedAddress("https://example.com/feed.xml"), true)
    expect("feed address: http", isFeedAddress("http://example.com/feed"), false)
    expect("feed address: words", isFeedAddress("my feed"), false)
    expect("presets: all https", presetFeeds.all { isFeedAddress(it.url) }, true)

    val a = (1..6).map { Headline("A$it", "A", "") }
    val b = (1..2).map { Headline("B$it", "B", "") }
    expect("mix: takes turns", mixHeadlines(listOf(a, b)).map { it.title }, listOf("A1", "B1", "A2", "B2", "A3", "A4"))
    expect("mix: total", mixHeadlines(listOf(a, a.map { it.copy(title = it.title + "x") }), total = 3).size, 3)
    expect("mix: no repeats", mixHeadlines(listOf(a, a)).size, 4)

    // The report
    val old = FetchedReport("Columbus, Ohio", listOf(DayWeather(20261111, "Clear")), listOf(Headline("Old", "NPR", "")), 100L)
    expect("report: weather failed, kept", buildReport("Columbus, Ohio", null, emptyList(), old, 200L).weather, old.weather)
    expect("report: new place, old weather dropped", buildReport("Dayton", null, emptyList(), old, 200L).weather, emptyList<DayWeather>())
    expect("report: news failed, kept", buildReport("Columbus, Ohio", emptyList(), null, old, 200L).headlines, old.headlines)
    expect("report: all failed, old time kept", buildReport("Columbus, Ohio", null, null, old, 200L).fetchedAt, 100L)
    expect("report: fresh time", buildReport("Columbus, Ohio", emptyList(), emptyList(), old, 200L).fetchedAt, 200L)
    val full = FetchedReport("Columbus, Ohio, United States", forecast.map { DayWeather(it.day, weatherLine(it)) },
        listOf(Headline("Tab\there", "NPR", "https://npr.org/a"), Headline("Line\nbreak", "BBC News", "")), 1234L)
    val back = reportFromRows(rowsFromText(rowsToText(reportToRows(full))))
    expect("report: round trip", back.copy(headlines = emptyList()), full.copy(headlines = emptyList()))
    expect("report: tabs and lines flattened", back.headlines.map { it.title }, listOf("Tab here", "Line break"))
    expect("report: unknown rows skipped", reportFromRows(rowsFromText("future\tx\ty\tz\t1\nfetched\t\t\t\t5")).fetchedAt, 5L)
    expect("report: junk lines skipped", rowsFromText("nonsense\nfetched\t\t\t\tnot-a-number").size, 0)

    println(if (failed == 0) "FETCHER: ALL PASSED" else "FETCHER: $failed FAILED")
    if (failed > 0) kotlin.system.exitProcess(1)
}
