package com.critter.prototype

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.critter.contract.FetchedReport
import com.critter.contract.ReportContract
import com.critter.contract.ReportRow
import com.critter.contract.reportFromRows
import java.util.TimeZone

// Reads the report the Critter Fetcher helper leaves. Critter only reads: it never sends the
// Fetcher anything, not even a question, so nothing about the owner can leave this way.

object FetchedNews {
    /** True when the Fetcher helper is installed and Critter is allowed to read its report. */
    fun installed(context: Context): Boolean =
        try {
            context.packageManager.getPackageInfo(ReportContract.FETCHER_PACKAGE, 0)
            context.checkSelfPermission(ReportContract.READ_PERMISSION) == PackageManager.PERMISSION_GRANTED
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }

    /** The latest report, or null if there's none. Quick, but call it off the main thread when you can. */
    fun read(context: Context): FetchedReport? {
        if (!installed(context)) return null
        return try {
            context.contentResolver.query(Uri.parse(ReportContract.REPORT_URI), null, null, null, null)?.use { cursor ->
                val rows = ArrayList<ReportRow>()
                while (cursor.moveToNext()) {
                    rows += ReportRow(
                        kind = cursor.getString(0) ?: "",
                        text = cursor.getString(1) ?: "",
                        detail = cursor.getString(2) ?: "",
                        link = cursor.getString(3) ?: "",
                        time = cursor.getLong(4),
                    )
                }
                if (rows.isEmpty()) null else reportFromRows(rows)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun today(): Int = dayNumber(System.currentTimeMillis(), TimeZone.getDefault())

    /** Today's forecast line, for the morning greeting, or null. */
    fun todaysWeather(context: Context): String? = weatherFor(read(context), today())

    /** What the critter says when asked about today's weather, or null if it doesn't know. */
    fun weatherAnswer(context: Context): String? = weatherSay(read(context), today())
}
