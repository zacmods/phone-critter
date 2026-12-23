package com.critter.fetcher

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.critter.contract.DayWeather
import com.critter.contract.FetchedReport
import com.critter.contract.Headline
import com.critter.contract.reportFromRows
import com.critter.contract.reportToRows
import com.critter.contract.rowsFromText
import com.critter.contract.rowsToText
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

// What the Fetcher does: downloads the weather for the owner's chosen place and the headlines from
// their chosen feeds, a few times a day, and keeps them as a report for Critter to read.
// It never receives anything from Critter. The only things it sends out are the requests below,
// which carry the chosen place's coordinates and nothing else.

/** The owner's choices, kept in the Fetcher's own settings. */
class FetcherSettings(context: Context) {
    private val prefs = context.getSharedPreferences("fetcher", Context.MODE_PRIVATE)

    var placeLabel: String?
        get() = prefs.getString("place_label", null)
        set(value) = prefs.edit().putString("place_label", value).apply()

    var latitude: Double
        get() = prefs.getString("latitude", null)?.toDoubleOrNull() ?: 0.0
        set(value) = prefs.edit().putString("latitude", value.toString()).apply()

    var longitude: Double
        get() = prefs.getString("longitude", null)?.toDoubleOrNull() ?: 0.0
        set(value) = prefs.edit().putString("longitude", value.toString()).apply()

    var celsius: Boolean
        get() = prefs.getBoolean("celsius", false)
        set(value) = prefs.edit().putBoolean("celsius", value).apply()

    /** Which ready-made feeds are switched on, by id. */
    var presetsOn: Set<String>
        get() = prefs.getStringSet("presets_on", setOf("npr"))?.toSet() ?: setOf("npr")
        set(value) = prefs.edit().putStringSet("presets_on", value).apply()

    /** Feed addresses the owner added. */
    var customFeeds: List<String>
        get() = (prefs.getString("custom_feeds", "") ?: "").split('\n').filter { it.isNotBlank() }
        set(value) = prefs.edit().putString("custom_feeds", value.joinToString("\n")).apply()

    var lastAttempt: Long
        get() = prefs.getLong("last_attempt", 0L)
        set(value) = prefs.edit().putLong("last_attempt", value).apply()

    var lastProblem: String?
        get() = prefs.getString("last_problem", null)
        set(value) = prefs.edit().putString("last_problem", value).apply()

    fun feeds(): List<Feed> =
        presetFeeds.filter { it.id in presetsOn } +
            customFeeds.map { url -> Feed(url, URL(url).host.removePrefix("www."), url) }
}

object Fetching {
    private const val JOB_ID = 4242
    private const val EVERY_MILLIS = 3L * 60 * 60 * 1000
    private const val REPORT_NAME = "report.txt"
    private const val WRITING_NAME = "writing.part"
    private const val MAX_BYTES = 2 * 1024 * 1024

    /** Fetches every 3 hours when there's internet, even after a restart. Safe to call often. */
    fun schedule(context: Context) {
        val jobs = context.getSystemService(JobScheduler::class.java) ?: return
        if (jobs.getPendingJob(JOB_ID) != null) return
        jobs.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(context, FetchJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(EVERY_MILLIS)
                .setPersisted(true)
                .build(),
        )
    }

    /** Downloads one address. Only https, and never more than 2 MB. */
    private fun download(address: String): ByteArray {
        val url = URL(address)
        require(url.protocol == "https") { "only https addresses" }
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("User-Agent", "CritterFetcher/0.11")
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("the site answered $code")
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) throw IllegalStateException("too big")
                }
                return out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Looks up places by name for the weather. Blocks, so call it off the main thread. */
    fun searchPlaces(name: String): List<Place> {
        val address = "https://geocoding-api.open-meteo.com/v1/search?count=6&language=en&format=json&name=" +
            URLEncoder.encode(name.trim(), "UTF-8")
        return parsePlaces(String(download(address), Charsets.UTF_8))
    }

    private fun reportFile(context: Context) = File(context.filesDir, REPORT_NAME)

    /** The report as it stands, or null if there isn't one yet. */
    fun currentReport(context: Context): FetchedReport? {
        val file = reportFile(context)
        if (!file.exists()) return null
        return try {
            reportFromRows(rowsFromText(file.readText()))
        } catch (e: Exception) {
            null
        }
    }

    /** Fetches everything now. Returns what went wrong, or null if all went well. Blocks. */
    @Synchronized
    fun fetchNow(context: Context): String? {
        val settings = FetcherSettings(context)
        val problems = ArrayList<String>()

        val place = settings.placeLabel
        val weather: List<DayWeather>? = if (place == null) {
            emptyList()
        } else {
            try {
                val address = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                        "&timezone=auto&forecast_days=2%s",
                    settings.latitude, settings.longitude,
                    if (settings.celsius) "" else "&temperature_unit=fahrenheit",
                )
                parseForecast(String(download(address), Charsets.UTF_8)).map { DayWeather(it.day, weatherLine(it)) }
            } catch (e: Exception) {
                problems += "Weather: ${e.message ?: e.javaClass.simpleName}"
                null
            }
        }

        val feeds = settings.feeds()
        val perFeed = ArrayList<List<Headline>>()
        for (feed in feeds) {
            try {
                perFeed += parseFeed(download(feed.url), feed.name)
            } catch (e: Exception) {
                problems += "${feed.name}: ${e.message ?: e.javaClass.simpleName}"
            }
        }
        val headlines: List<Headline>? = when {
            feeds.isEmpty() -> emptyList()
            perFeed.isEmpty() -> null
            else -> mixHeadlines(perFeed)
        }

        val report = buildReport(place, weather, headlines, currentReport(context), System.currentTimeMillis())
        val temp = File(context.filesDir, WRITING_NAME)
        try {
            temp.writeText(rowsToText(reportToRows(report)))
            if (!temp.renameTo(reportFile(context))) {
                reportFile(context).delete()
                temp.renameTo(reportFile(context))
            }
        } finally {
            temp.delete()
        }

        val problem = if (problems.isEmpty()) null else problems.joinToString("\n")
        settings.lastAttempt = System.currentTimeMillis()
        settings.lastProblem = problem
        return problem
    }
}

/** Android runs this every few hours when there's internet. */
class FetchJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        Thread {
            try {
                Fetching.fetchNow(applicationContext)
            } catch (e: Exception) {
                // Recorded as the last problem where possible; try again next time.
            }
            jobFinished(params, false)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true
}
