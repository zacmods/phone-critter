package com.critter.fetcher

import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.critter.contract.FetchedReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

/** The Fetcher's only screen: where the owner chooses what it fetches. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fetching.schedule(this)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { FetcherScreen() }
            }
        }
    }
}

@Composable
private fun FetcherScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { FetcherSettings(context.applicationContext) }

    var place by remember { mutableStateOf(settings.placeLabel) }
    var placeQuery by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var celsius by remember { mutableStateOf(settings.celsius) }
    var presetsOn by remember { mutableStateOf(settings.presetsOn) }
    var custom by remember { mutableStateOf(settings.customFeeds) }
    var customDraft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf<FetchedReport?>(null) }
    var lastAttempt by remember { mutableStateOf(settings.lastAttempt) }
    var lastProblem by remember { mutableStateOf(settings.lastProblem) }

    fun refreshReport() {
        scope.launch {
            report = withContext(Dispatchers.IO) { Fetching.currentReport(context) }
            lastAttempt = settings.lastAttempt
            lastProblem = settings.lastProblem
        }
    }

    fun fetchNow() {
        if (busy) return
        busy = true
        message = "Fetching..."
        scope.launch {
            val problem = withContext(Dispatchers.IO) {
                try {
                    Fetching.fetchNow(context)
                } catch (e: Exception) {
                    e.message ?: e.javaClass.simpleName
                }
            }
            busy = false
            message = if (problem == null) "Done. Critter can see the new report." else "Some of it didn't work:\n$problem"
            refreshReport()
        }
    }

    LaunchedEffect(Unit) { refreshReport() }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Critter Fetcher", style = MaterialTheme.typography.titleLarge)
        Text(
            "Critter has no internet, so it can't get the weather or the news itself. This helper fetches the public " +
                "things you choose here, a few times a day, and leaves them for Critter to read. Critter never sends it " +
                "anything, so nothing about you leaves your phone this way. The weather and news sites see this phone's " +
                "internet address and the place you choose, like any weather app would.",
            style = MaterialTheme.typography.bodySmall,
        )

        HorizontalDivider()
        Text("Weather", style = MaterialTheme.typography.titleMedium)
        Text(
            if (place == null) "No place chosen, so no weather." else "For $place.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = placeQuery,
                onValueChange = { placeQuery = it.take(60) },
                label = { Text("Town or city") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                enabled = !busy && placeQuery.isNotBlank(),
                onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        val found = withContext(Dispatchers.IO) {
                            try {
                                Fetching.searchPlaces(placeQuery)
                            } catch (e: Exception) {
                                null
                            }
                        }
                        busy = false
                        results = found.orEmpty()
                        message = when {
                            found == null -> "Couldn't search just now. Is the phone online?"
                            found.isEmpty() -> "No places by that name."
                            else -> null
                        }
                    }
                },
            ) { Text("Find") }
        }
        for (result in results) {
            OutlinedButton(
                onClick = {
                    settings.placeLabel = result.label
                    settings.latitude = result.latitude
                    settings.longitude = result.longitude
                    place = result.label
                    results = emptyList()
                    placeQuery = ""
                    fetchNow()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(result.label) }
        }
        if (place != null) {
            TextButton(onClick = {
                settings.placeLabel = null
                place = null
                fetchNow()
            }) { Text("No weather") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Celsius instead of Fahrenheit", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = celsius, onCheckedChange = {
                celsius = it
                settings.celsius = it
                if (place != null) fetchNow()
            })
        }

        HorizontalDivider()
        Text("News", style = MaterialTheme.typography.titleMedium)
        for (feed in presetFeeds) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(feed.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = feed.id in presetsOn, onCheckedChange = { on ->
                    presetsOn = if (on) presetsOn + feed.id else presetsOn - feed.id
                    settings.presetsOn = presetsOn
                })
            }
        }
        for (url in custom) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(url, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    custom = custom - url
                    settings.customFeeds = custom
                }) { Text("Remove") }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = customDraft,
                onValueChange = { customDraft = it.take(300) },
                label = { Text("Another feed's address (https://...)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val url = customDraft.trim()
                if (isFeedAddress(url) && url !in custom) {
                    custom = custom + url
                    settings.customFeeds = custom
                    customDraft = ""
                    message = null
                } else {
                    message = "That doesn't look like a feed address. It should start with https://"
                }
            }) { Text("Add") }
        }

        HorizontalDivider()
        Button(onClick = { fetchNow() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Working..." else "Fetch now")
        }
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        Text(
            if (lastAttempt == 0L) "It fetches about every 3 hours when the phone is online. Nothing fetched yet."
            else "It fetches about every 3 hours when the phone is online. Last try: " +
                DateFormat.getTimeFormat(context).format(Date(lastAttempt)) +
                (if (lastProblem == null) "." else ", with problems:\n$lastProblem"),
            style = MaterialTheme.typography.bodySmall,
        )

        val shown = report
        if (shown != null) {
            Text("What Critter can see", style = MaterialTheme.typography.titleMedium)
            for (day in shown.weather) {
                Text("${day.day % 10000 / 100}/${day.day % 100}: ${day.line}", style = MaterialTheme.typography.bodyMedium)
            }
            for (headline in shown.headlines) {
                Text("${headline.source}: ${headline.title}", style = MaterialTheme.typography.bodySmall)
            }
        }

        HorizontalDivider()
        Text(
            "Weather data by Open-Meteo.com (CC BY 4.0), free for personal, non-commercial use. " +
                "Headlines come from each feed and link to the full story on its site.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
