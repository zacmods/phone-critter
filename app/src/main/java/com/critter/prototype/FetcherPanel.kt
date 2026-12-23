package com.critter.prototype

import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.critter.contract.FetchedReport
import com.critter.contract.ReportContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.TimeZone

/** The Fetcher helper section in Controls: whether it's installed, and what it last brought. */
@Composable
fun FetcherSection() {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<FetchedReport?>(null) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            installed = FetchedNews.installed(context)
            report = FetchedNews.read(context)
        }
    }

    Text("Weather and news", style = MaterialTheme.typography.titleMedium)
    if (!installed) {
        Text(
            "The critter doesn't use the internet, so it can't get the weather or news itself. The Critter Fetcher " +
                "helper is a separate app that can: it fetches only what you choose and leaves it for the critter to " +
                "read. The critter never sends it anything. It isn't installed.",
            style = MaterialTheme.typography.bodySmall,
        )
        return
    }
    val shown = report
    val today = dayNumber(System.currentTimeMillis(), TimeZone.getDefault())
    val lines = ArrayList<String>()
    if (shown == null || shown.fetchedAt == 0L) {
        lines += "The Fetcher helper is installed but hasn't fetched anything yet. Open it to choose a place and news feeds."
    } else {
        lines += "From the Fetcher helper, last fetched at ${DateFormat.getTimeFormat(context).format(Date(shown.fetchedAt))}."
        lines += weatherSay(shown, today) ?: "No weather for today. Choose a place in the Fetcher helper."
        val news = freshHeadlines(shown, System.currentTimeMillis())
        lines += if (news.isEmpty()) "No fresh headlines." else "${news.size} headlines. Ask \"what's the news\" to see them."
    }
    Text(lines.joinToString("\n"), style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = {
        context.packageManager.getLaunchIntentForPackage(ReportContract.FETCHER_PACKAGE)?.let { startActivitySafely(context, it) }
    }) { Text("Open the Fetcher helper") }
}
