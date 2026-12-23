package com.critter.fetcher

import com.critter.contract.DayWeather
import com.critter.contract.FetchedReport
import com.critter.contract.Headline
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.roundToInt

// The Fetcher's plain logic: reading the weather service's answers and news feeds, and turning
// them into short lines. No Android code in here, so it can be tested on any computer.

// ---- A small JSON reader (Android has one, but it can't be tested off the phone) ----

/** Thrown for JSON that can't be read. */
class BadJson(message: String) : Exception(message)

/** Reads JSON into maps, lists, strings, numbers (Double), booleans and nulls. */
fun parseJson(text: String): Any? {
    val reader = JsonReader(text)
    val value = reader.value()
    reader.skipSpace()
    if (!reader.atEnd()) throw BadJson("extra text after the JSON")
    return value
}

private class JsonReader(private val s: String) {
    private var i = 0

    fun atEnd() = i >= s.length

    fun skipSpace() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    fun value(): Any? {
        skipSpace()
        if (atEnd()) throw BadJson("it ended early")
        return when (val c = s[i]) {
            '{' -> obj()
            '[' -> list()
            '"' -> string()
            't' -> word("true", true)
            'f' -> word("false", false)
            'n' -> word("null", null)
            else -> if (c == '-' || c.isDigit()) number() else throw BadJson("unexpected '$c'")
        }
    }

    private fun word(w: String, v: Any?): Any? {
        if (!s.startsWith(w, i)) throw BadJson("expected $w")
        i += w.length
        return v
    }

    private fun number(): Double {
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
        return s.substring(start, i).toDoubleOrNull() ?: throw BadJson("bad number")
    }

    private fun string(): String {
        i++ // opening quote
        val out = StringBuilder()
        while (true) {
            if (atEnd()) throw BadJson("unfinished text")
            val c = s[i++]
            when (c) {
                '"' -> return out.toString()
                '\\' -> {
                    if (atEnd()) throw BadJson("unfinished text")
                    when (val e = s[i++]) {
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        'r' -> out.append('\r')
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'u' -> {
                            if (i + 4 > s.length) throw BadJson("bad \\u")
                            out.append(s.substring(i, i + 4).toIntOrNull(16)?.toChar() ?: throw BadJson("bad \\u"))
                            i += 4
                        }
                        else -> out.append(e)
                    }
                }
                else -> out.append(c)
            }
        }
    }

    private fun list(): List<Any?> {
        i++
        val out = ArrayList<Any?>()
        skipSpace()
        if (!atEnd() && s[i] == ']') {
            i++
            return out
        }
        while (true) {
            out += value()
            skipSpace()
            if (atEnd()) throw BadJson("unfinished list")
            when (s[i++]) {
                ',' -> continue
                ']' -> return out
                else -> throw BadJson("expected , or ]")
            }
        }
    }

    private fun obj(): Map<String, Any?> {
        i++
        val out = LinkedHashMap<String, Any?>()
        skipSpace()
        if (!atEnd() && s[i] == '}') {
            i++
            return out
        }
        while (true) {
            skipSpace()
            if (atEnd() || s[i] != '"') throw BadJson("expected a name")
            val key = string()
            skipSpace()
            if (atEnd() || s[i++] != ':') throw BadJson("expected :")
            out[key] = value()
            skipSpace()
            if (atEnd()) throw BadJson("unfinished object")
            when (s[i++]) {
                ',' -> continue
                '}' -> return out
                else -> throw BadJson("expected , or }")
            }
        }
    }
}

private fun Any?.field(name: String): Any? = (this as? Map<*, *>)?.get(name)
private fun Any?.items(): List<Any?> = (this as? List<*>) ?: emptyList()
private fun Any?.number(): Double? = this as? Double
private fun Any?.text(): String? = this as? String

// ---- Places (Open-Meteo's geocoding service) ----

/** A place the owner can pick for the weather. */
data class Place(val name: String, val region: String, val country: String, val latitude: Double, val longitude: Double) {
    /** Like "Columbus, Ohio, United States". */
    val label: String get() = listOf(name, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

/** The places in a geocoding answer. */
fun parsePlaces(json: String): List<Place> =
    parseJson(json).field("results").items().mapNotNull { r ->
        Place(
            name = r.field("name").text() ?: return@mapNotNull null,
            region = r.field("admin1").text() ?: "",
            country = r.field("country").text() ?: "",
            latitude = r.field("latitude").number() ?: return@mapNotNull null,
            longitude = r.field("longitude").number() ?: return@mapNotNull null,
        )
    }

// ---- The forecast (Open-Meteo's forecast service) ----

/** One day of the daily forecast. [day] is yyyymmdd at the place. [rainChance] is 0 to 100, or null. */
data class DayForecast(val day: Int, val code: Int, val high: Double, val low: Double, val rainChance: Int?)

/** The days in a forecast answer that asked for weather_code, temperature_2m_max/min and precipitation_probability_max. */
fun parseForecast(json: String): List<DayForecast> {
    val daily = parseJson(json).field("daily") ?: throw BadJson("no daily forecast")
    val days = daily.field("time").items()
    val codes = daily.field("weather_code").items()
    val highs = daily.field("temperature_2m_max").items()
    val lows = daily.field("temperature_2m_min").items()
    val rain = daily.field("precipitation_probability_max").items()
    return days.indices.mapNotNull { n ->
        val date = days[n].text() ?: return@mapNotNull null
        DayForecast(
            day = date.replace("-", "").toIntOrNull() ?: return@mapNotNull null,
            code = codes.getOrNull(n).number()?.toInt() ?: return@mapNotNull null,
            high = highs.getOrNull(n).number() ?: return@mapNotNull null,
            low = lows.getOrNull(n).number() ?: return@mapNotNull null,
            rainChance = rain.getOrNull(n).number()?.roundToInt(),
        )
    }
}

/** The WMO weather codes Open-Meteo uses, in plain words. */
fun weatherWords(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mostly clear"
    2 -> "Partly cloudy"
    3 -> "Cloudy"
    45, 48 -> "Foggy"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63 -> "Rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    71, 73 -> "Snow"
    75 -> "Heavy snow"
    77 -> "Snow grains"
    80, 81 -> "Showers"
    82 -> "Heavy showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorms"
    96, 99 -> "Thunderstorms with hail"
    else -> "Mixed weather"
}

private fun snowy(code: Int) = code in 71..77 || code in 85..86

/** A day as one short line: "Rain, high 54°, low 41°, 80% chance of rain". The chance is left out below 30%. */
fun weatherLine(day: DayForecast): String {
    val parts = mutableListOf(weatherWords(day.code), "high ${day.high.roundToInt()}°", "low ${day.low.roundToInt()}°")
    val chance = day.rainChance
    if (chance != null && chance >= 30) parts += "$chance% chance of ${if (snowy(day.code)) "snow" else "rain"}"
    return parts.joinToString(", ")
}

// ---- News feeds (RSS or Atom) ----

/** A news feed the owner can switch on. */
data class Feed(val id: String, val name: String, val url: String)

/** Ready-made feeds. All are free, public RSS feeds. */
val presetFeeds = listOf(
    Feed("npr", "NPR", "https://feeds.npr.org/1001/rss.xml"),
    Feed("bbc", "BBC News", "https://feeds.bbci.co.uk/news/rss.xml"),
    Feed("pbs", "PBS NewsHour", "https://www.pbs.org/newshour/feeds/rss/headlines"),
)

/** A feed address the owner typed: only https web addresses. */
fun isFeedAddress(text: String): Boolean = Regex("""^https://[^\s/]+\.[^\s/]+(/\S*)?$""").matches(text.trim())

private fun tidy(text: String): String = text.replace(Regex("""<[^>]*>"""), "").replace(Regex("""\s+"""), " ").trim()

/** The headlines in an RSS or Atom feed, newest first as the feed lists them. */
fun parseFeed(bytes: ByteArray, sourceName: String): List<Headline> {
    val factory = DocumentBuilderFactory.newInstance()
    // A feed is data, never instructions: don't follow references to other files.
    try {
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    } catch (e: Exception) {
        // This parser doesn't offer the switch; it doesn't load other files either.
    }
    factory.isExpandEntityReferences = false
    factory.isNamespaceAware = false
    val doc = try {
        val builder = factory.newDocumentBuilder()
        // Problems are reported by throwing, not printed.
        builder.setErrorHandler(object : org.xml.sax.ErrorHandler {
            override fun warning(e: org.xml.sax.SAXParseException) = Unit
            override fun error(e: org.xml.sax.SAXParseException) = throw e
            override fun fatalError(e: org.xml.sax.SAXParseException) = throw e
        })
        builder.parse(ByteArrayInputStream(bytes))
    } catch (e: Exception) {
        throw BadJson("not a news feed (${e.javaClass.simpleName})")
    }
    val out = ArrayList<Headline>()
    val items = doc.getElementsByTagName("item")
    for (n in 0 until items.length) {
        val item = items.item(n) as? org.w3c.dom.Element ?: continue
        val title = tidy(item.getElementsByTagName("title").item(0)?.textContent ?: "")
        val link = (item.getElementsByTagName("link").item(0)?.textContent ?: "").trim()
        if (title.isNotEmpty()) out += Headline(title, sourceName, link)
    }
    val entries = doc.getElementsByTagName("entry")
    for (n in 0 until entries.length) {
        val entry = entries.item(n) as? org.w3c.dom.Element ?: continue
        val title = tidy(entry.getElementsByTagName("title").item(0)?.textContent ?: "")
        val links = entry.getElementsByTagName("link")
        var link = ""
        for (k in 0 until links.length) {
            val l = links.item(k) as? org.w3c.dom.Element ?: continue
            if (l.getAttribute("rel").let { it.isEmpty() || it == "alternate" }) {
                link = l.getAttribute("href").trim()
                break
            }
        }
        if (title.isNotEmpty()) out += Headline(title, sourceName, link)
    }
    return out
}

/** A few from each feed, taken in turn, so one busy feed doesn't crowd out the rest. */
fun mixHeadlines(perFeed: List<List<Headline>>, eachFeed: Int = 4, total: Int = 10): List<Headline> {
    val out = ArrayList<Headline>()
    for (round in 0 until eachFeed) {
        for (feed in perFeed) {
            val item = feed.getOrNull(round) ?: continue
            if (out.none { it.title == item.title }) out += item
            if (out.size >= total) return out
        }
    }
    return out
}

/**
 * The new report. Anything that couldn't be fetched this time ([weather] or [headlines] null)
 * is kept from the [previous] report rather than lost.
 */
fun buildReport(
    place: String?,
    weather: List<DayWeather>?,
    headlines: List<Headline>?,
    previous: FetchedReport?,
    now: Long,
): FetchedReport = FetchedReport(
    place = place,
    weather = weather ?: if (place != null && previous?.place == place) previous.weather else emptyList(),
    headlines = headlines ?: previous?.headlines ?: emptyList(),
    fetchedAt = if (weather == null && headlines == null) previous?.fetchedAt ?: 0L else now,
)
